package dev.akashmg.kybflow.vendors;

import dev.akashmg.kybflow.checks.CheckRequest;
import dev.akashmg.kybflow.checks.Finding;
import dev.akashmg.kybflow.checks.VendorResult;
import dev.akashmg.kybflow.util.IndianIds;
import dev.akashmg.kybflow.util.NameMatcher;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** GSTIN rules shared by every GST vendor: checksum, PAN type, state, registry status and name. */
final class GstinCheck {

    static final List<String> FAIL_CODES = List.of("GSTIN_INVALID", "GSTIN_NOT_FOUND", "GSTIN_CANCELLED");

    private GstinCheck() {}

    static VendorResult run(CheckRequest req, MockRegistry registry) {
        List<Finding> findings = new ArrayList<>();
        String gstin = req.gstin() == null ? "" : req.gstin().trim().toUpperCase(Locale.ROOT);
        if (!IndianIds.isValidGstin(gstin)) {
            findings.add(new Finding("GSTIN_INVALID", "GSTIN '" + gstin + "' fails the format or checksum test."));
            return VendorResult.of(findings, FAIL_CODES);
        }
        String pan = IndianIds.panFromGstin(gstin);
        if (IndianIds.panHolderType(pan) != 'C') {
            findings.add(new Finding("GSTIN_PAN_NOT_COMPANY",
                    "PAN " + pan + " inside the GSTIN is not a company PAN (type " + IndianIds.panHolderType(pan) + ")."));
        }
        if (req.cin() != null && IndianIds.isValidCin(req.cin())) {
            String fromGst = IndianIds.gstStateToCinState(gstin);
            String fromCin = IndianIds.cinState(req.cin());
            if (fromGst != null && !fromGst.equals(fromCin)) {
                findings.add(new Finding("GSTIN_STATE_MISMATCH", "GST is registered in " + IndianIds.gstState(gstin)
                        + " but the company is incorporated in " + fromCin + ". Fine for a branch, worth a look."));
            }
        }
        MockRegistry.GstRecord rec = registry.gst(gstin);
        if (rec == null) {
            findings.add(new Finding("GSTIN_NOT_FOUND", "No GST registration found for " + gstin + "."));
            return VendorResult.of(findings, FAIL_CODES);
        }
        switch (rec.status()) {
            case "CANCELLED" -> findings.add(new Finding("GSTIN_CANCELLED", "GST registration is cancelled."));
            case "SUSPENDED" -> findings.add(new Finding("GSTIN_SUSPENDED", "GST registration is suspended."));
            default -> { }
        }
        double score = Math.max(NameMatcher.similarity(req.legalName(), rec.legalName()),
                NameMatcher.similarity(req.legalName(), rec.tradeName()));
        if (score < 0.85) {
            findings.add(new Finding("GSTIN_NAME_MISMATCH", "Legal name on GST is '" + rec.legalName()
                    + "', which does not match '" + req.legalName() + "' (similarity " + pct(score) + ")."));
        } else if (score < 0.95) {
            findings.add(new Finding("GSTIN_NAME_PARTIAL", "GST name '" + rec.legalName() + "' is close but not exact ("
                    + pct(score) + ")."));
        }
        return VendorResult.of(findings, FAIL_CODES);
    }

    static String pct(double score) {
        return Math.round(score * 100) + "%";
    }
}
