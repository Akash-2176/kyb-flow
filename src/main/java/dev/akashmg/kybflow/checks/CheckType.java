package dev.akashmg.kybflow.checks;

public enum CheckType {
    /** GST registration: format, checksum, status and legal name. */
    GSTIN,
    /** Company master data from the corporate registry: status, age, directors. */
    MCA,
    /** Entity and directors screened against sanctions lists. */
    SANCTIONS
}
