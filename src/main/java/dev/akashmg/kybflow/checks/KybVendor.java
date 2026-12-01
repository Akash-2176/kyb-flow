package dev.akashmg.kybflow.checks;

/** A data provider for one kind of check. Several vendors can serve the same check type. */
public interface KybVendor {
    String name();
    CheckType type();
    VendorResult check(CheckRequest request) throws Exception;
}
