package org.commonprovenanceframework.e2e.ingestion.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LinkBundleResponse(
        String bundleId,
        List<String> connectorIds,
        Map<String, String> sourceVersions,
        List<SubmissionDto> submissions
) {
}
