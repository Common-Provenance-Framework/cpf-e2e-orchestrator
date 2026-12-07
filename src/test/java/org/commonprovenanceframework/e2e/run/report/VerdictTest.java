package org.commonprovenanceframework.e2e.run.report;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class VerdictTest {

    @Test
    void aggregate_failedAmongSkipped_isFailed() {
        Verdict aggregated = Verdict.aggregate(List.of(Verdict.SKIPPED, Verdict.FAILED));

        assertThat(aggregated).isEqualTo(Verdict.FAILED);
    }

    @Test
    void aggregate_noVerdicts_isSkipped() {
        Verdict aggregated = Verdict.aggregate(List.of());

        assertThat(aggregated).isEqualTo(Verdict.SKIPPED);
    }
}
