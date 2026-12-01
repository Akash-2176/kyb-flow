package dev.akashmg.kybflow.checks;

public enum Outcome {
    PASS, WARN, FAIL,
    /** Every vendor for this check failed or timed out. */
    ERROR
}
