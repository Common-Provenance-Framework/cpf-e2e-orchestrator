package org.commonprovenanceframework.e2e.nro.client.dto;

public record SignatureVerificationRequest(
        String organizationId,
        String graph,
        String signature
) {
}
