package org.commonprovenanceframework.e2e.ingestion.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Optional;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SubmissionDto(
        String bundleId,
        String graph,
        Integer status,
        String transportError
) {

    public static Optional<SubmissionDto> forVersion(List<SubmissionDto> submissions, String versionId) {
        if (submissions == null) {
            return Optional.empty();
        }
        return submissions.stream()
                .filter(submission -> submission.bundleId() != null)
                .filter(submission -> submission.bundleId().substring(submission.bundleId().indexOf(':') + 1)
                        .equals(versionId))
                .findFirst();
    }
}
