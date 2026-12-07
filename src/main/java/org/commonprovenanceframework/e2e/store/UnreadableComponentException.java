package org.commonprovenanceframework.e2e.store;

public class UnreadableComponentException extends RuntimeException {

    private final String bundleId;
    private final String reason;

    public UnreadableComponentException(String bundleId, String reason, Throwable cause) {
        super(String.format("Component '%s' was served but could not be read: %s", bundleId, reason), cause);
        this.bundleId = bundleId;
        this.reason = reason;
    }

    public String bundleId() {
        return bundleId;
    }

    public String reason() {
        return reason;
    }
}
