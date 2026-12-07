package org.commonprovenanceframework.e2e.nro.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RegisteredOrganizationResponse(
        String id,
        String clientCertificate,
        List<String> revokedCertificates
) {
}
