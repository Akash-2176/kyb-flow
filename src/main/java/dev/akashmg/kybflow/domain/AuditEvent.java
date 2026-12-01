package dev.akashmg.kybflow.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** Append-only trail of who did what to a case. */
@Entity
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private KybCase kybCase;

    private Instant at;
    private String actor;
    private String action;

    @Column(length = 2000)
    private String note;

    protected AuditEvent() {}

    public AuditEvent(Instant at, String actor, String action, String note) {
        this.at = at;
        this.actor = actor;
        this.action = action;
        this.note = note;
    }

    void setKybCase(KybCase kybCase) { this.kybCase = kybCase; }
    public Long getId() { return id; }
    public Instant getAt() { return at; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public String getNote() { return note; }
}
