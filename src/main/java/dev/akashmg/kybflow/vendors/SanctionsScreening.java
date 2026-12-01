package dev.akashmg.kybflow.vendors;

import dev.akashmg.kybflow.checks.*;
import dev.akashmg.kybflow.util.NameMatcher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Screens the company against entity entries and each director against individual entries.
 * Above the match threshold it is a hit. Between the two thresholds it is a possible match for a
 * human to clear, which is where most false positives land.
 */
@Component
public class SanctionsScreening implements KybVendor {

    static final List<String> FAIL_CODES = List.of("SANCTIONS_ENTITY_MATCH", "SANCTIONS_PERSON_MATCH");

    private final SanctionsList list;
    private final SimulatedNetwork network;
    private final double matchAt;
    private final double reviewAt;

    public SanctionsScreening(SanctionsList list, Environment env,
                              @Value("${kyb.sanctions.match-threshold:0.93}") double matchAt,
                              @Value("${kyb.sanctions.review-threshold:0.86}") double reviewAt) {
        this.list = list;
        this.network = new SimulatedNetwork(name(), env);
        this.matchAt = matchAt;
        this.reviewAt = reviewAt;
    }

    @Override
    public String name() {
        return "local-screening";
    }

    @Override
    public CheckType type() {
        return CheckType.SANCTIONS;
    }

    @Override
    public VendorResult check(CheckRequest request) throws Exception {
        network.call();
        List<Finding> findings = new ArrayList<>();
        screen(request.legalName(), SanctionsList.Kind.ENTITY, "Company", "SANCTIONS_ENTITY_MATCH", findings);
        for (String director : request.directors()) {
            screen(director, SanctionsList.Kind.INDIVIDUAL, "Director", "SANCTIONS_PERSON_MATCH", findings);
        }
        return VendorResult.of(findings, FAIL_CODES);
    }

    private void screen(String name, SanctionsList.Kind kind, String label, String hitCode, List<Finding> findings) {
        if (NameMatcher.normalize(name).length() < 4) return;
        SanctionsList.Entry best = null;
        double bestScore = 0;
        for (SanctionsList.Entry e : list.entries()) {
            if (e.kind() != kind) continue;
            double s = NameMatcher.similarity(name, e.name());
            if (s > bestScore) { bestScore = s; best = e; }
        }
        if (best == null || bestScore < reviewAt) return;
        String detail = label + " '" + name + "' vs '" + best.name() + "' (" + best.source() + " " + best.id()
                + ", program " + best.program() + "), " + GstinCheck.pct(bestScore) + " similar.";
        findings.add(bestScore >= matchAt
                ? new Finding(hitCode, detail)
                : new Finding("SANCTIONS_POSSIBLE_MATCH", detail + " Likely a false positive, but a human has to clear it."));
    }
}
