package org.commonprovenanceframework.e2e.ingestion.client.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record LinkBundleRequest(
        String bundleName,
        int branching,
        List<Source> sources
) {

    public record Source(
            String organizationId,
            String bundleId,
            String connectorId,
            String versionBundleId
    ) {
    }
}
