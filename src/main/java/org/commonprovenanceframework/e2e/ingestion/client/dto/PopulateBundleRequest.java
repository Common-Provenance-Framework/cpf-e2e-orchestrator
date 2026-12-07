package org.commonprovenanceframework.e2e.ingestion.client.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PopulateBundleRequest(
        String bundleId,
        String connectorId,
        String type,
        int entityCount,
        String externalId
) {
}
