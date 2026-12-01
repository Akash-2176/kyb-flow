package dev.akashmg.kybflow.vendors;

import dev.akashmg.kybflow.checks.CheckRequest;
import dev.akashmg.kybflow.checks.Finding;
import dev.akashmg.kybflow.checks.VendorResult;
import dev.akashmg.kybflow.util.IndianIds;
import dev.akashmg.kybflow.util.NameMatcher;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Corporate registry rules: CIN format, company status, name, age, filings and directors. */
final class McaCheck {

    static final List<String> FAIL_CODES = List.of("CIN_INVALID", "CIN_NOT_FOUND", "MCA_STRUCK_OFF", "MCA_UNDER_LIQUIDATION");

    private McaCheck() {}

    static VendorResult run(CheckRequest req, MockRegistry registry, Clock clock) {
        List<Finding> findings = new ArrayList<>();
        String cin = req.cin() == null ? "" : req.cin().trim().toUpperCase(Locale.ROOT);
        if (!IndianIds.isValidCin(cin)) {
            findings.add(new Finding("CIN_INVALID", "CIN '" + cin + "' is not a valid 21-character CIN."));
            return VendorResult.of(findings, FAIL_CODES);
        }
        MockRegistry.McaRecord rec = registry.mca(cin);
        if (rec == null) {
            findings.add(new Finding("CIN_NOT_FOUND", "No company found for CIN " + cin + "."));
            return VendorResult.of(findings, FAIL_CODES);
        }
        switch (rec.status()) {
            case "STRIKE_OFF" -> findings.add(new Finding("MCA_STRUCK_OFF", "Company was struck off the register."));
            case "UNDER_LIQUIDATION" -> findings.add(new Finding("MCA_UNDER_LIQUIDATION", "Company is under liquidation."));
            case "DORMANT" -> findings.add(new Finding("MCA_DORMANT", "Company is marked dormant."));
            default -> { }
        }
        double nameScore = NameMatcher.similarity(req.legalName(), rec.name());
        if (nameScore < 0.85) {
            findings.add(new Finding("MCA_NAME_MISMATCH", "Registered name is '" + rec.name() + "' ("
                    + GstinCheck.pct(nameScore) + " match)."));
        }
        LocalDate today = LocalDate.now(clock);
        long ageMonths = ChronoUnit.MONTHS.between(rec.incorporatedOn(), today);
        if (ageMonths < 6) {
            findings.add(new Finding("MCA_RECENTLY_INCORPORATED",
                    "Incorporated on " + rec.incorporatedOn() + ", " + ageMonths + " months ago."));
        }
        if (rec.lastAnnualFiling() != null && ChronoUnit.MONTHS.between(rec.lastAnnualFiling(), today) > 18) {
            findings.add(new Finding("MCA_FILINGS_OVERDUE", "Last annual filing was on " + rec.lastAnnualFiling() + "."));
        }
        for (String director : req.directors()) {
            double best = rec.directors().stream().mapToDouble(d -> NameMatcher.similarity(director, d)).max().orElse(0);
            if (best < 0.9) {
                findings.add(new Finding("MCA_DIRECTOR_NOT_LISTED",
                        "'" + director + "' is not on the registry's director list " + rec.directors() + "."));
            }
        }
        return VendorResult.of(findings, FAIL_CODES);
    }
}
