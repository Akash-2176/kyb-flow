package dev.akashmg.kybflow.risk;

import dev.akashmg.kybflow.checks.CheckRun;
import dev.akashmg.kybflow.checks.Finding;
import dev.akashmg.kybflow.domain.RiskLevel;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Turns findings into a score with a reason for every point. Rules, not a model, so a compliance
 * team can read and sign off on exactly how a case was scored.
 */
@Component
public class RiskEngine {

    public record Assessment(int score, RiskLevel level, List<String> reasons, boolean needsHuman) {}

    static final Map<String, Integer> POINTS = Map.ofEntries(
            Map.entry("GSTIN_INVALID", 40),
            Map.entry("GSTIN_NOT_FOUND", 40),
            Map.entry("GSTIN_CANCELLED", 50),
            Map.entry("GSTIN_SUSPENDED", 35),
            Map.entry("GSTIN_NAME_MISMATCH", 25),
            Map.entry("GSTIN_NAME_PARTIAL", 5),
            Map.entry("GSTIN_PAN_NOT_COMPANY", 15),
            Map.entry("GSTIN_STATE_MISMATCH", 5),
            Map.entry("CIN_INVALID", 40),
            Map.entry("CIN_NOT_FOUND", 40),
            Map.entry("MCA_STRUCK_OFF", 60),
            Map.entry("MCA_UNDER_LIQUIDATION", 60),
            Map.entry("MCA_DORMANT", 25),
            Map.entry("MCA_NAME_MISMATCH", 25),
            Map.entry("MCA_RECENTLY_INCORPORATED", 10),
            Map.entry("MCA_FILINGS_OVERDUE", 15),
            Map.entry("MCA_DIRECTOR_NOT_LISTED", 15),
            Map.entry("SANCTIONS_ENTITY_MATCH", 100),
            Map.entry("SANCTIONS_PERSON_MATCH", 70),
            Map.entry("SANCTIONS_POSSIBLE_MATCH", 20),
            Map.entry("CHECK_UNAVAILABLE", 20));

    public static final int MEDIUM_FROM = 20;
    public static final int HIGH_FROM = 60;

    public Assessment assess(List<CheckRun> runs) {
        int score = 0;
        boolean needsHuman = false;
        List<String> reasons = new ArrayList<>();
        for (CheckRun run : runs) {
            for (Finding f : run.result().findings()) {
                int points = POINTS.getOrDefault(f.code(), 10);
                score += points;
                reasons.add("+" + points + " " + f.code() + ": " + f.message());
                if (f.code().startsWith("SANCTIONS_") || f.code().equals("CHECK_UNAVAILABLE")) {
                    needsHuman = true;
                }
            }
        }
        score = Math.min(score, 100);
        RiskLevel level = score >= HIGH_FROM ? RiskLevel.HIGH : score >= MEDIUM_FROM ? RiskLevel.MEDIUM : RiskLevel.LOW;
        return new Assessment(score, level, reasons, needsHuman || level != RiskLevel.LOW);
    }
}
