package dev.akashmg.kybflow.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "kyb_case")
public class KybCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String legalName;
    private String gstin;
    private String cin;

    @ElementCollection
    @OrderColumn
    private List<String> directors = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    private CaseStatus status;

    private int riskScore;

    @Enumerated(EnumType.STRING)
    private RiskLevel riskLevel;

    @ElementCollection
    @OrderColumn
    @Column(length = 500)
    private List<String> riskReasons = new ArrayList<>();

    @Column(length = 4000)
    private String summary;
    private String summaryBy;

    private Instant createdAt;
    private Instant decidedAt;
    private String decidedBy;

    @Column(length = 2000)
    private String decisionNote;

    @OneToMany(mappedBy = "kybCase", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<CheckResult> checks = new ArrayList<>();

    @OneToMany(mappedBy = "kybCase", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<AuditEvent> events = new ArrayList<>();

    protected KybCase() {}

    public KybCase(String legalName, String gstin, String cin, List<String> directors, Instant createdAt) {
        this.legalName = legalName;
        this.gstin = gstin;
        this.cin = cin;
        this.directors = new ArrayList<>(directors);
        this.createdAt = createdAt;
    }

    public void addCheck(CheckResult check) {
        check.setKybCase(this);
        checks.add(check);
    }

    public void addEvent(AuditEvent event) {
        event.setKybCase(this);
        events.add(event);
    }

    public Long getId() { return id; }
    public String getLegalName() { return legalName; }
    public String getGstin() { return gstin; }
    public String getCin() { return cin; }
    public List<String> getDirectors() { return directors; }
    public CaseStatus getStatus() { return status; }
    public void setStatus(CaseStatus status) { this.status = status; }
    public int getRiskScore() { return riskScore; }
    public void setRiskScore(int riskScore) { this.riskScore = riskScore; }
    public RiskLevel getRiskLevel() { return riskLevel; }
    public void setRiskLevel(RiskLevel riskLevel) { this.riskLevel = riskLevel; }
    public List<String> getRiskReasons() { return riskReasons; }
    public void setRiskReasons(List<String> reasons) { this.riskReasons.clear(); this.riskReasons.addAll(reasons); }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getSummaryBy() { return summaryBy; }
    public void setSummaryBy(String summaryBy) { this.summaryBy = summaryBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDecidedAt() { return decidedAt; }
    public void setDecidedAt(Instant decidedAt) { this.decidedAt = decidedAt; }
    public String getDecidedBy() { return decidedBy; }
    public void setDecidedBy(String decidedBy) { this.decidedBy = decidedBy; }
    public String getDecisionNote() { return decisionNote; }
    public void setDecisionNote(String decisionNote) { this.decisionNote = decisionNote; }
    public List<CheckResult> getChecks() { return checks; }
    public List<AuditEvent> getEvents() { return events; }
}
