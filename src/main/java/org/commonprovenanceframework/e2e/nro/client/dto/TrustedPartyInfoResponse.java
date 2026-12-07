package org.commonprovenanceframework.e2e.nro.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TrustedPartyInfoResponse(
        String id
) {
}
