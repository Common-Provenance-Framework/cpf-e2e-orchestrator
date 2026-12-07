package org.commonprovenanceframework.e2e.nro.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TrustedPartyDocumentResponse(
        String id,
        String certDigest,
        String graph,
        String signature
) {
}
