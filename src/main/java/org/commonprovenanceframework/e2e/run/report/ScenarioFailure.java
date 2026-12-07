package org.commonprovenanceframework.e2e.run.report;

import java.util.List;

public record ScenarioFailure(
        ScenarioOperation operation,
        String subject,
        String expected,
        String actual,
        String reason,
        List<SubmissionReport> submissions
) {

    public ScenarioFailure {
        submissions = List.copyOf(submissions);
    }

    public ScenarioFailure(ScenarioOperation operation, String subject, String expected, String actual,
            String reason) {
        this(operation, subject, expected, actual, reason, List.of());
    }
}
