package dev.akashmg.kybflow.domain;

public enum CaseStatus {
    /** Every check passed with low risk. No human needed. */
    AUTO_APPROVED,
    /** Waiting for a compliance reviewer. */
    IN_REVIEW,
    APPROVED,
    REJECTED
}
