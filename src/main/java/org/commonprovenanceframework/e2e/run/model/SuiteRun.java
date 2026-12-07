package org.commonprovenanceframework.e2e.run.model;

import java.time.Instant;
import java.util.UUID;

public record SuiteRun(
        UUID id,
        SuiteRunState state,
        Instant triggeredAt,
        Instant startedAt,
        Instant finishedAt,
        String report,
        String deployment
) {
}
