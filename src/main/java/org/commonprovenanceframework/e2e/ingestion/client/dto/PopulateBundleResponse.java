package org.commonprovenanceframework.e2e.ingestion.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PopulateBundleResponse(
        String versionId,
        List<SubmissionDto> submissions
) {
}
