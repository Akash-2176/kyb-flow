package dev.akashmg.kybflow.domain;

import dev.akashmg.kybflow.checks.CheckType;
import dev.akashmg.kybflow.checks.Outcome;
import jakarta.persistence.*;
import java.time.Instant;

/** One check on a case: which vendor answered, what it found and how many vendors were tried. */
@Entity
public class CheckResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private KybCase kybCase;

    @Enumerated(EnumType.STRING)
    private CheckType type;

    @Enumerated(EnumType.STRING)
    private Outcome outcome;

    private String vendor;
    private boolean fellBack;
    private long latencyMs;
    private Instant ranAt;

    /** Findings as "CODE: message" lines. */
    @Column(length = 4000)
    private String findings;

    /** Every vendor attempt in order, such as "gstn-direct: timed out after 800 ms". */
    @Column(length = 2000)
    private String attempts;

    protected CheckResult() {}

    public CheckResult(CheckType type, Outcome outcome, String vendor, boolean fellBack, long latencyMs,
                       Instant ranAt, String findings, String attempts) {
        this.type = type;
        this.outcome = outcome;
        this.vendor = vendor;
        this.fellBack = fellBack;
        this.latencyMs = latencyMs;
        this.ranAt = ranAt;
        this.findings = findings;
        this.attempts = attempts;
    }

    void setKybCase(KybCase kybCase) { this.kybCase = kybCase; }
    public Long getId() { return id; }
    public CheckType getType() { return type; }
    public Outcome getOutcome() { return outcome; }
    public String getVendor() { return vendor; }
    public boolean isFellBack() { return fellBack; }
    public long getLatencyMs() { return latencyMs; }
    public Instant getRanAt() { return ranAt; }
    public String getFindings() { return findings; }
    public String getAttempts() { return attempts; }
}
