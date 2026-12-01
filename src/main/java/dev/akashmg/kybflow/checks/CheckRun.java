package dev.akashmg.kybflow.checks;

import java.util.List;

/** The result of one check type after routing: which vendor answered and every attempt on the way. */
public record CheckRun(CheckType type, String vendor, VendorResult result, List<String> attempts,
                       boolean fellBack, long latencyMs) {}
