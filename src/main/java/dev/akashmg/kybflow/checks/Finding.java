package dev.akashmg.kybflow.checks;

/** One thing a check noticed. The code drives the risk score, the message is for the reviewer. */
public record Finding(String code, String message) {
    @Override
    public String toString() {
        return code + ": " + message;
    }
}
