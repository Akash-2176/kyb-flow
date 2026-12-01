package dev.akashmg.kybflow.checks;

import java.util.List;

public record VendorResult(Outcome outcome, List<Finding> findings) {

    public static VendorResult of(List<Finding> findings, List<String> failCodes) {
        if (findings.isEmpty()) return new VendorResult(Outcome.PASS, findings);
        boolean fail = findings.stream().anyMatch(f -> failCodes.contains(f.code()));
        return new VendorResult(fail ? Outcome.FAIL : Outcome.WARN, findings);
    }
}
