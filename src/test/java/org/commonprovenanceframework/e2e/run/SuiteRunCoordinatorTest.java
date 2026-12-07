package org.commonprovenanceframework.e2e.run;

import org.commonprovenanceframework.e2e.run.model.SuiteRun;
import org.commonprovenanceframework.e2e.run.model.SuiteRunState;
import org.commonprovenanceframework.e2e.run.report.SuiteReport;
import org.commonprovenanceframework.e2e.run.report.Verdict;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.notNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SuiteRunCoordinatorTest {

    private final UUID id = UUID.randomUUID();
    private final SuiteRunStore store = mock(SuiteRunStore.class);
    private final SuiteRunner runner = mock(SuiteRunner.class);
    private final ExecutorService executor = mock(ExecutorService.class);
    private final SuiteRunCoordinator coordinator = new SuiteRunCoordinator(
            store, runner, executor, new ObjectMapper());

    @Test
    void tick_runnerReportsPassed_finishesTheRunPassed() {
        givenPendingRunQueuedAMinuteAgo();
        givenExecutorRunsTasksInline();
        when(runner.run(id.toString())).thenReturn(reportWithVerdict(Verdict.PASSED));

        coordinator.tick();

        verify(store).markRunning(eq(id), any(Instant.class));
        verify(store).markFinished(eq(id), eq(SuiteRunState.PASSED), any(Instant.class), notNull());
    }

    @Test
    void tick_runnerThrows_finishesTheRunFailedWithoutReport() {
        givenPendingRunQueuedAMinuteAgo();
        givenExecutorRunsTasksInline();
        when(runner.run(anyString())).thenThrow(new IllegalStateException("runner failed"));

        coordinator.tick();

        verify(store).markRunning(eq(id), any(Instant.class));
        verify(store).markFinished(eq(id), eq(SuiteRunState.FAILED), any(Instant.class), isNull());
        verify(store, times(1)).markFinished(any(), any(), any(), any());
    }

    @Test
    void trigger_revisionThatAlreadyHasARun_returnsThatRun() {
        SuiteRun known = new SuiteRun(id, SuiteRunState.RUNNING, Instant.now(), Instant.now(), null, null, "{}");
        when(store.findByRevision("r1")).thenReturn(Optional.of(known));

        assertThat(coordinator.trigger("{\"revision\":\"r1\"}")).isEqualTo(known);

        verify(store, never()).createPending(any(), any(), any(), any());
        verify(store, never()).markFinished(any(), any(), any(), any());
    }

    @Test
    void trigger_newRevision_supersedesThePendingRunAndQueuesANewOne() {
        givenPendingRunQueuedAMinuteAgo();
        String deployment = "{\"revision\":\"r2\"}";

        coordinator.trigger(deployment);

        verify(store).markFinished(eq(id), eq(SuiteRunState.SUPERSEDED), any(Instant.class), isNull());
        verify(store).createPending(any(UUID.class), any(Instant.class), eq("r2"), eq(deployment));
    }

    private void givenPendingRunQueuedAMinuteAgo() {
        when(store.findPending()).thenReturn(Optional.of(
                new SuiteRun(id, SuiteRunState.PENDING, Instant.now().minusSeconds(60), null, null, null, null)));
    }

    private void givenExecutorRunsTasksInline() {
        when(executor.submit(any(Runnable.class))).thenAnswer(invocation -> {
            invocation.<Runnable>getArgument(0).run();
            return null;
        });
    }

    private SuiteReport reportWithVerdict(Verdict verdict) {
        return new SuiteReport(id.toString(), Instant.EPOCH, Instant.EPOCH, verdict, null, List.of());
    }
}
