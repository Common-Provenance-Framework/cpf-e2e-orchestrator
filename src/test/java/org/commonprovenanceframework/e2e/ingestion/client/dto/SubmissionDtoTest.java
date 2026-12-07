package org.commonprovenanceframework.e2e.ingestion.client.dto;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SubmissionDtoTest {

    @Test
    void forVersion_prefixedBundleIdWhoseLocalPartIsTheVersion_findsIt() {
        SubmissionDto prefixed = submission("storage:a-v1");
        SubmissionDto other = submission("a-v2");

        Optional<SubmissionDto> found = SubmissionDto.forVersion(List.of(prefixed, other), "a-v1");

        assertThat(found).contains(prefixed);
    }

    @Test
    void forVersion_localPartOnlyStartingWithTheVersion_findsNothing() {
        SubmissionDto longerLocalPart = submission("storage:a-v10");

        Optional<SubmissionDto> found = SubmissionDto.forVersion(List.of(longerLocalPart), "a-v1");

        assertThat(found).isEmpty();
    }

    private static SubmissionDto submission(String bundleId) {
        return new SubmissionDto(bundleId, "{}", 201, null);
    }
}
