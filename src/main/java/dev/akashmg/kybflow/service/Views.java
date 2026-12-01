package dev.akashmg.kybflow.service;

import dev.akashmg.kybflow.ai.ReviewSummary;
import dev.akashmg.kybflow.checks.CheckType;
import dev.akashmg.kybflow.checks.Outcome;
import dev.akashmg.kybflow.domain.CaseStatus;
import dev.akashmg.kybflow.domain.RiskLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class Views {

    private Views() {}

    public record OpenCaseRequest(
            @NotBlank @Size(max = 200) String legalName,
            @NotBlank @Size(max = 20) String gstin,
            @NotBlank @Size(max = 30) String cin,
            @Size(max = 20) List<@NotBlank @Size(max = 120) String> directors) {}

    public enum Decision { APPROVE, REJECT }

    public record DecisionRequest(Decision decision, @NotBlank String reviewer, String note) {}

    public record CaseView(Long id, String legalName, String gstin, String cin, CaseStatus status,
                           int riskScore, RiskLevel riskLevel, int findings, Instant createdAt) {}

    public record CheckView(CheckType type, Outcome outcome, String vendor, boolean fellBack, long latencyMs,
                            List<String> findings, List<String> attempts) {}

    public record EventView(Instant at, String actor, String action, String note) {}

    public record CaseDetail(CaseView kybCase, List<String> directors, List<String> riskReasons,
                             ReviewSummary summary, String summaryBy, List<CheckView> checks,
                             String decidedBy, String decisionNote, List<EventView> events) {}
}
