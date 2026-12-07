package org.commonprovenanceframework.e2e.nro;

public class UnverifiableEvidenceException extends RuntimeException {

    private final String bundleId;

    public UnverifiableEvidenceException(String bundleId, String reason, Throwable cause) {
        super(
                String.format("Evidence for component '%s' was served but could not be read: %s", bundleId, reason),
                cause);
        this.bundleId = bundleId;
    }

    public String bundleId() {
        return bundleId;
    }
}
