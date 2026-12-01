package dev.akashmg.kybflow.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.akashmg.kybflow.ai.CaseFacts;
import dev.akashmg.kybflow.ai.ReviewSummary;
import dev.akashmg.kybflow.ai.SummaryService;
import dev.akashmg.kybflow.checks.*;
import dev.akashmg.kybflow.domain.*;
import dev.akashmg.kybflow.risk.RiskEngine;
import dev.akashmg.kybflow.service.Views.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CaseService {

    /** An approval over a sanctions hit needs a written reason at least this long. */
    static final int OVERRIDE_NOTE_MIN = 30;

    private final KybCaseRepository cases;
    private final CheckOrchestrator orchestrator;
    private final RiskEngine risk;
    private final SummaryService summaries;
    private final ObjectMapper mapper;
    private final Clock clock;

    public CaseService(KybCaseRepository cases, CheckOrchestrator orchestrator, RiskEngine risk,
                       SummaryService summaries, ObjectMapper mapper, Clock clock) {
        this.cases = cases;
        this.orchestrator = orchestrator;
        this.risk = risk;
        this.summaries = summaries;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public CaseDetail open(OpenCaseRequest req, String actor) {
        List<String> directors = req.directors() == null ? List.of()
                : req.directors().stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
        KybCase c = new KybCase(req.legalName().trim(), req.gstin().trim().toUpperCase(Locale.ROOT),
                req.cin().trim().toUpperCase(Locale.ROOT), directors, Instant.now(clock));
        c.addEvent(new AuditEvent(Instant.now(clock), actor, "OPENED", null));
        runChecks(c, actor);
        return detail(cases.save(c));
    }

    @Transactional
    public CaseDetail rerun(long id, String actor) {
        KybCase c = find(id);
        if (c.getStatus() == CaseStatus.APPROVED || c.getStatus() == CaseStatus.REJECTED) {
            throw new IllegalStateException("Case " + id + " is already decided (" + c.getStatus() + ").");
        }
        c.getChecks().clear();
        runChecks(c, actor);
        return detail(c);
    }

    @Transactional
    public CaseDetail decide(long id, DecisionRequest req) {
        KybCase c = find(id);
        if (c.getStatus() != CaseStatus.IN_REVIEW) {
            throw new IllegalStateException("Only cases in review can be decided. Case " + id + " is " + c.getStatus() + ".");
        }
        if (req.decision() == null) throw new IllegalArgumentException("decision must be APPROVE or REJECT.");
        String note = req.note() == null ? "" : req.note().trim();
        boolean sanctionsHit = c.getRiskReasons().stream()
                .anyMatch(r -> r.contains("SANCTIONS_ENTITY_MATCH") || r.contains("SANCTIONS_PERSON_MATCH"));
        if (req.decision() == Decision.APPROVE && sanctionsHit && note.length() < OVERRIDE_NOTE_MIN) {
            throw new IllegalArgumentException("Approving over a sanctions match needs a written reason of at least "
                    + OVERRIDE_NOTE_MIN + " characters.");
        }
        if (req.decision() == Decision.REJECT && note.isEmpty()) {
            throw new IllegalArgumentException("A rejection needs a note saying why.");
        }
        Instant now = Instant.now(clock);
        c.setStatus(req.decision() == Decision.APPROVE ? CaseStatus.APPROVED : CaseStatus.REJECTED);
        c.setDecidedAt(now);
        c.setDecidedBy(req.reviewer().trim());
        c.setDecisionNote(note.isEmpty() ? null : note);
        c.addEvent(new AuditEvent(now, req.reviewer().trim(), c.getStatus().name(),
                (sanctionsHit && req.decision() == Decision.APPROVE ? "Override of sanctions match. " : "") + note));
        return detail(c);
    }

    @Transactional(readOnly = true)
    public List<CaseView> list(CaseStatus status) {
        List<KybCase> found = status == null ? cases.findAllByOrderByIdDesc()
                : cases.findByStatusOrderByRiskScoreDescIdAsc(status);
        return found.stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public CaseDetail get(long id) {
        return detail(find(id));
    }

    private void runChecks(KybCase c, String actor) {
        CheckRequest request = new CheckRequest(c.getLegalName(), c.getGstin(), c.getCin(), c.getDirectors());
        List<CheckRun> runs = orchestrator.runAll(request);
        Instant now = Instant.now(clock);
        for (CheckRun run : runs) {
            c.addCheck(new CheckResult(run.type(), run.result().outcome(), run.vendor(), run.fellBack(),
                    run.latencyMs(), now, lines(run.result().findings()), String.join("\n", run.attempts())));
        }
        RiskEngine.Assessment a = risk.assess(runs);
        c.setRiskScore(a.score());
        c.setRiskLevel(a.level());
        c.setRiskReasons(a.reasons());
        c.setStatus(a.needsHuman() ? CaseStatus.IN_REVIEW : CaseStatus.AUTO_APPROVED);

        String fallbacks = runs.stream().filter(CheckRun::fellBack)
                .map(r -> r.type() + " via " + (r.vendor() == null ? "no vendor" : r.vendor()))
                .collect(Collectors.joining(", "));
        c.addEvent(new AuditEvent(now, "kyb-flow", "CHECKS_RUN", "Score " + a.score() + " (" + a.level() + "), "
                + c.getStatus() + (fallbacks.isEmpty() ? "" : ". Failover used: " + fallbacks) + ". Requested by " + actor + "."));

        List<String> checkLines = runs.stream()
                .map(r -> r.type() + " " + r.result().outcome() + " via " + r.vendor())
                .toList();
        SummaryService.Result s = summaries.summarize(new CaseFacts(c.getLegalName(), c.getGstin(), c.getCin(),
                c.getDirectors(), a.score(), a.level().name(), a.reasons(), checkLines));
        try {
            c.setSummary(mapper.writeValueAsString(s.summary()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        c.setSummaryBy(s.by());
    }

    private KybCase find(long id) {
        return cases.findById(id).orElseThrow(() -> new NoSuchElementException("No case with id " + id + "."));
    }

    private CaseView view(KybCase c) {
        return new CaseView(c.getId(), c.getLegalName(), c.getGstin(), c.getCin(), c.getStatus(), c.getRiskScore(),
                c.getRiskLevel(), c.getRiskReasons().size(), c.getCreatedAt());
    }

    private CaseDetail detail(KybCase c) {
        ReviewSummary summary = null;
        if (c.getSummary() != null) {
            try {
                summary = mapper.readValue(c.getSummary(), ReviewSummary.class);
            } catch (JsonProcessingException ignored) {
                // A malformed stored summary should not hide the rest of the case.
            }
        }
        List<CheckView> checks = c.getChecks().stream().map(r -> new CheckView(r.getType(), r.getOutcome(),
                r.getVendor(), r.isFellBack(), r.getLatencyMs(), split(r.getFindings()), split(r.getAttempts()))).toList();
        List<EventView> events = c.getEvents().stream()
                .map(e -> new EventView(e.getAt(), e.getActor(), e.getAction(), e.getNote())).toList();
        return new CaseDetail(view(c), List.copyOf(c.getDirectors()), List.copyOf(c.getRiskReasons()), summary,
                c.getSummaryBy(), checks, c.getDecidedBy(), c.getDecisionNote(), events);
    }

    private static String lines(List<Finding> findings) {
        return findings.stream().map(Finding::toString).collect(Collectors.joining("\n"));
    }

    private static List<String> split(String s) {
        return s == null || s.isBlank() ? List.of() : List.of(s.split("\n"));
    }
}
