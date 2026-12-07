package org.commonprovenanceframework.e2e.store.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record StoredDocumentResponse(
        String graph,
        String jwt
) {

    public boolean hasGraph() {
        return graph != null && !graph.isBlank();
    }
}
