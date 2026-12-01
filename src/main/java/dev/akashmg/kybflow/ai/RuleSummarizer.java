package dev.akashmg.kybflow.ai;

import java.util.ArrayList;
import java.util.List;

/** Offline summary built from the findings. Used when no API key is set or the model call fails. */
public class RuleSummarizer implements Summarizer {

    @Override
    public String name() {
        return "rules";
    }

    @Override
    public ReviewSummary summarize(CaseFacts f) {
        List<String> ask = new ArrayList<>();
        String joined = String.join(" ", f.riskReasons());
        if (joined.contains("GSTIN_NAME") || joined.contains("MCA_NAME")) ask.add("Can you share the GST certificate showing the legal name?");
        if (joined.contains("MCA_DIRECTOR_NOT_LISTED")) ask.add("Can you share the latest DIR-12 or list of current directors?");
        if (joined.contains("MCA_RECENTLY_INCORPORATED")) ask.add("Can you share a recent bank statement and proof of business address?");
        if (joined.contains("MCA_FILINGS_OVERDUE")) ask.add("Why are the annual filings overdue, and when will they be filed?");
        if (joined.contains("SANCTIONS_POSSIBLE_MATCH") || joined.contains("SANCTIONS_PERSON_MATCH")) {
            ask.add("Can you share ID proof with date of birth for the flagged name, so the sanctions match can be checked?");
        }
        if (joined.contains("GSTIN_STATE_MISMATCH")) ask.add("Is this GSTIN for a branch in another state?");

        String suggestion;
        if (joined.contains("SANCTIONS_ENTITY_MATCH") || joined.contains("SANCTIONS_PERSON_MATCH")
                || joined.contains("MCA_STRUCK_OFF") || joined.contains("MCA_UNDER_LIQUIDATION")
                || joined.contains("GSTIN_CANCELLED")) {
            suggestion = "REJECT";
        } else if (f.riskScore() >= 20 || joined.contains("CHECK_UNAVAILABLE") || joined.contains("SANCTIONS_POSSIBLE")) {
            suggestion = "REQUEST_INFO";
        } else {
            suggestion = "APPROVE";
        }
        String summary = f.riskReasons().isEmpty()
                ? f.legalName() + " passed GST, MCA and sanctions checks with nothing to flag."
                : f.legalName() + " scored " + f.riskScore() + " (" + f.riskLevel() + "). Main issue: "
                  + f.riskReasons().get(0).replaceFirst("^\\+\\d+ ", "")
                  + (f.riskReasons().size() > 1 ? " Plus " + (f.riskReasons().size() - 1) + " more finding(s)." : "");
        return new ReviewSummary(summary, suggestion, ask);
    }
}
