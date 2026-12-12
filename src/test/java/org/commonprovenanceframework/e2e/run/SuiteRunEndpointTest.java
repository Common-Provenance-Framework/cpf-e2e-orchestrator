package org.commonprovenanceframework.e2e.run;

import org.commonprovenanceframework.e2e.run.SuiteRunEndpoint.RunPage;
import org.commonprovenanceframework.e2e.run.SuiteRunEndpoint.RunSummary;
import org.commonprovenanceframework.e2e.run.model.SuiteRun;
import org.commonprovenanceframework.e2e.run.model.SuiteRunState;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SuiteRunEndpointTest {

    private final SuiteRunStore store = mock(SuiteRunStore.class);
    private final SuiteRunEndpoint endpoint = new SuiteRunEndpoint(
            new SuiteRunCoordinator(store, mock(SuiteRunner.class), mock(ExecutorService.class), new ObjectMapper()),
            new ObjectMapper());

    @Test
    void runs_secondPage_returnsItsRunsWithoutReportAndThePageCounts() {
        UUID id = UUID.randomUUID();
        Instant triggeredAt = Instant.parse("2026-12-12T10:00:00Z");
        Instant startedAt = triggeredAt.plusSeconds(5);
        Instant finishedAt = triggeredAt.plusSeconds(60);
        SuiteRun run = new SuiteRun(id, SuiteRunState.PASSED, triggeredAt, startedAt, finishedAt, "{}", "{}");
        when(store.findLatest(1, 2)).thenReturn(new PageImpl<>(List.of(run), PageRequest.of(1, 2), 3));

        assertThat(endpoint.runs(1, 2)).isEqualTo(new RunPage(
                List.of(new RunSummary(id, SuiteRunState.PASSED, triggeredAt, startedAt, finishedAt)), 1, 2, 3, 2));
    }
}
