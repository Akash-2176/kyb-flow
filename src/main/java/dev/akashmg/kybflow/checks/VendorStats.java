package dev.akashmg.kybflow.checks;

import org.springframework.stereotype.Component;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** In-memory success and latency counters per vendor, for the health panel. */
@Component
public class VendorStats {

    public record Snapshot(String vendor, CheckType type, long calls, long failures, long avgLatencyMs) {}

    private record Counter(CheckType type, AtomicLong calls, AtomicLong failures, AtomicLong totalMs) {}

    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    public void record(KybVendor vendor, boolean ok, long latencyMs) {
        Counter c = counters.computeIfAbsent(vendor.name(),
                n -> new Counter(vendor.type(), new AtomicLong(), new AtomicLong(), new AtomicLong()));
        c.calls().incrementAndGet();
        if (!ok) c.failures().incrementAndGet();
        c.totalMs().addAndGet(latencyMs);
    }

    public List<Snapshot> snapshot() {
        return counters.entrySet().stream()
                .map(e -> {
                    Counter c = e.getValue();
                    long calls = c.calls().get();
                    return new Snapshot(e.getKey(), c.type(), calls, c.failures().get(),
                            calls == 0 ? 0 : c.totalMs().get() / calls);
                })
                .sorted(Comparator.comparing(Snapshot::type).thenComparing(Snapshot::vendor))
                .toList();
    }
}
