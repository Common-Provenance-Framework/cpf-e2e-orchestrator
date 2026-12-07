package org.commonprovenanceframework.e2e.ingestion.model;

import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import org.commonprovenanceframework.e2e.run.report.ScenarioOperation;

import java.util.List;

public record IngestionFailure(ScenarioOperation operation, String subject, String expected, String actual,
        List<SubmissionDto> submissions) {

    public IngestionFailure {
        submissions = List.copyOf(submissions);
    }

    public IngestionFailure(ScenarioOperation operation, String subject, String expected, String actual) {
        this(operation, subject, expected, actual, List.of());
    }
}
