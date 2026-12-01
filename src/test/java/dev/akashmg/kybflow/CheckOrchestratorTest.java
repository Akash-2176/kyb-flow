package dev.akashmg.kybflow;

import dev.akashmg.kybflow.checks.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CheckOrchestratorTest {

    private static final CheckRequest REQ = new CheckRequest("Acme", "x", "y", List.of());

    private static KybVendor vendor(String name, CheckType type, VendorCall call) {
        return new KybVendor() {
            public String name() { return name; }
            public CheckType type() { return type; }
            public VendorResult check(CheckRequest r) throws Exception { return call.run(); }
        };
    }

    interface VendorCall { VendorResult run() throws Exception; }

    private static final VendorCall OK = () -> new VendorResult(Outcome.PASS, List.of());

    private CheckOrchestrator orchestrator(List<KybVendor> vendors, long timeoutMs, List<String> gstOrder) {
        return new CheckOrchestrator(vendors, new VendorStats(), timeoutMs, gstOrder, List.of(), List.of());
    }

    @Test
    void fallsBackWhenPrimaryErrors() {
        var o = orchestrator(List.of(
                vendor("backup", CheckType.GSTIN, OK),
                vendor("primary", CheckType.GSTIN, () -> { throw new IllegalStateException("HTTP 503"); })),
                500, List.of("primary", "backup"));
        CheckRun run = o.runAll(REQ).stream().filter(r -> r.type() == CheckType.GSTIN).findFirst().orElseThrow();
        assertThat(run.vendor()).isEqualTo("backup");
        assertThat(run.fellBack()).isTrue();
        assertThat(run.attempts()).hasSize(2);
        assertThat(run.attempts().get(0)).contains("primary").contains("HTTP 503");
    }

    @Test
    void fallsBackWhenPrimaryIsTooSlow() {
        var o = orchestrator(List.of(
                vendor("slow", CheckType.GSTIN, () -> { Thread.sleep(2_000); return new VendorResult(Outcome.PASS, List.of()); }),
                vendor("fast", CheckType.GSTIN, OK)),
                100, List.of("slow", "fast"));
        CheckRun run = o.runAll(REQ).stream().filter(r -> r.type() == CheckType.GSTIN).findFirst().orElseThrow();
        assertThat(run.vendor()).isEqualTo("fast");
        assertThat(run.attempts().get(0)).contains("timed out");
        assertThat(run.latencyMs()).isLessThan(1_500);
    }

    @Test
    void reportsUnavailableWhenEveryVendorFails() {
        var o = orchestrator(List.of(vendor("only", CheckType.MCA, () -> { throw new RuntimeException("down"); })),
                100, List.of());
        CheckRun run = o.runAll(REQ).stream().filter(r -> r.type() == CheckType.MCA).findFirst().orElseThrow();
        assertThat(run.result().outcome()).isEqualTo(Outcome.ERROR);
        assertThat(run.result().findings().get(0).code()).isEqualTo("CHECK_UNAVAILABLE");
    }
}
