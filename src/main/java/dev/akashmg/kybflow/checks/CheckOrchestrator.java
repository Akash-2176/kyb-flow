package dev.akashmg.kybflow.checks;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.*;

/**
 * Runs every check type in parallel. For each type it tries the vendors in routing order and falls
 * back to the next one when a vendor errors or misses its timeout, so one bad provider does not
 * block onboarding.
 */
@Component
public class CheckOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(CheckOrchestrator.class);

    private final Map<CheckType, List<KybVendor>> routes = new EnumMap<>(CheckType.class);
    private final VendorStats stats;
    private final long timeoutMs;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public CheckOrchestrator(List<KybVendor> vendors, VendorStats stats,
                             @Value("${kyb.vendor-timeout-ms:800}") long timeoutMs,
                             @Value("${kyb.routing.gstin:}") List<String> gstinOrder,
                             @Value("${kyb.routing.mca:}") List<String> mcaOrder,
                             @Value("${kyb.routing.sanctions:}") List<String> sanctionsOrder) {
        this.stats = stats;
        this.timeoutMs = timeoutMs;
        Map<CheckType, List<String>> order = Map.of(
                CheckType.GSTIN, gstinOrder, CheckType.MCA, mcaOrder, CheckType.SANCTIONS, sanctionsOrder);
        for (CheckType type : CheckType.values()) {
            List<String> wanted = order.get(type);
            List<KybVendor> forType = new ArrayList<>(vendors.stream().filter(v -> v.type() == type).toList());
            forType.sort(Comparator.comparingInt(v -> {
                int i = wanted.indexOf(v.name());
                return i < 0 ? Integer.MAX_VALUE : i;
            }));
            routes.put(type, forType);
        }
    }

    public List<KybVendor> route(CheckType type) {
        return routes.getOrDefault(type, List.of());
    }

    public List<CheckRun> runAll(CheckRequest request) {
        List<Future<CheckRun>> futures = Arrays.stream(CheckType.values())
                .map(type -> executor.submit(() -> runOne(type, request)))
                .toList();
        List<CheckRun> runs = new ArrayList<>();
        for (Future<CheckRun> f : futures) {
            try {
                runs.add(f.get());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while running checks", e);
            } catch (ExecutionException e) {
                throw new IllegalStateException("Check failed unexpectedly", e.getCause());
            }
        }
        return runs;
    }

    CheckRun runOne(CheckType type, CheckRequest request) {
        List<String> attempts = new ArrayList<>();
        long started = System.nanoTime();
        List<KybVendor> vendors = route(type);
        for (int i = 0; i < vendors.size(); i++) {
            KybVendor vendor = vendors.get(i);
            long t0 = System.nanoTime();
            Future<VendorResult> call = executor.submit(() -> vendor.check(request));
            try {
                VendorResult result = call.get(timeoutMs, TimeUnit.MILLISECONDS);
                long ms = millisSince(t0);
                stats.record(vendor, true, ms);
                attempts.add(vendor.name() + ": ok in " + ms + " ms");
                return new CheckRun(type, vendor.name(), result, attempts, i > 0, millisSince(started));
            } catch (TimeoutException e) {
                call.cancel(true);
                stats.record(vendor, false, timeoutMs);
                attempts.add(vendor.name() + ": timed out after " + timeoutMs + " ms");
            } catch (ExecutionException e) {
                stats.record(vendor, false, millisSince(t0));
                attempts.add(vendor.name() + ": " + e.getCause().getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                attempts.add(vendor.name() + ": interrupted");
                break;
            }
            log.warn("{} check: vendor {} failed, trying the next one", type, vendor.name());
        }
        VendorResult unavailable = new VendorResult(Outcome.ERROR, List.of(new Finding("CHECK_UNAVAILABLE",
                "No vendor could complete the " + type + " check (" + vendors.size() + " tried). Needs a manual look.")));
        return new CheckRun(type, null, unavailable, attempts, vendors.size() > 1, millisSince(started));
    }

    private static long millisSince(long nanos) {
        return (System.nanoTime() - nanos) / 1_000_000;
    }
}
