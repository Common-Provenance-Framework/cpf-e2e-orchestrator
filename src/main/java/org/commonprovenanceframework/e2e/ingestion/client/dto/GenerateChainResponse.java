package org.commonprovenanceframework.e2e.ingestion.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GenerateChainResponse(
        List<GeneratedBundle> bundles,
        List<SubmissionDto> submissions
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeneratedBundle(String bundleId, List<String> connectorIds) {
    }
}
