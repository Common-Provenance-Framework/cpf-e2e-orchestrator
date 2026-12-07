package org.commonprovenanceframework.e2e.run.report;

import java.time.Instant;
import java.util.List;

public record SuiteReport(
        String runId,
        Instant startedAt,
        Instant finishedAt,
        Verdict verdict,
        String reason,
        List<ScenarioReport> scenarios
) {
}
