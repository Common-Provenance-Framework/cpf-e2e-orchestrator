package org.commonprovenanceframework.e2e.run;

import org.commonprovenanceframework.e2e.run.report.SuiteReport;
import org.commonprovenanceframework.e2e.run.report.Verdict;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import org.commonprovenanceframework.e2e.run.model.SuiteRun;
import org.commonprovenanceframework.e2e.run.model.SuiteRunState;

@Service
@Slf4j
@RequiredArgsConstructor
public class SuiteRunCoordinator {

    private final SuiteRunStore store;
    private final SuiteRunner runner;
    private final ExecutorService suiteRunExecutor;
    private final ObjectMapper objectMapper;
    private volatile UUID executing;
    private volatile Future<?> execution;

    public synchronized SuiteRun trigger(String deployment) {
        String revision = deployment == null ? null : objectMapper.readTree(deployment).path("revision").stringValue(null);
        Optional<SuiteRun> existing = revision == null ? store.findPending() : store.findByRevision(revision);
        if (existing.isPresent()) {
            log.info("Trigger folded into run {}", existing.get().id());
            return existing.get();
        }
        if (revision != null) {
            supersede(revision);
        }

        UUID id = UUID.randomUUID();
        SuiteRun queued = store.createPending(id, Instant.now(), revision, deployment);
        log.info("Queued suite run {}", id);
        return queued;
    }

    private void supersede(String revision) {
        Instant now = Instant.now();
        store.findPending().ifPresent(run -> store.markFinished(run.id(), SuiteRunState.SUPERSEDED, now, null));
        if (busy()) {
            store.markFinished(executing, SuiteRunState.SUPERSEDED, now, null);
            execution.cancel(true);
            log.info("Suite run {} superseded by revision {}", executing, revision);
        }
    }

    private boolean busy() {
        return execution != null && !execution.isDone();
    }

    public Optional<SuiteRun> status(UUID runId) {
        return store.findById(runId);
    }

    public Page<SuiteRun> runs(int page, int size) {
        return store.findLatest(page, size);
    }

    @Scheduled(fixedDelayString = "${e2e.run.poll-interval:PT5S}")
    public synchronized void tick() {
        if (busy()) {
            return;
        }
        Optional<SuiteRun> pending = store.findPending();
        if (pending.isEmpty()) {
            return;
        }

        SuiteRun run = pending.get();
        store.markRunning(run.id(), Instant.now());
        executing = run.id();
        execution = suiteRunExecutor.submit(() -> execute(run.id()));
    }

    @EventListener(ApplicationReadyEvent.class)
    public void abandonInterruptedRuns() {
        int abandoned = store.abortRunning(Instant.now());
        if (abandoned > 0) {
            log.warn("Abandoned {} run(s) interrupted by a previous instance", abandoned);
            trigger(null);
        }
    }

    private void execute(UUID runId) {
        try {
            log.info("Starting suite run {}", runId);
            SuiteReport report = runner.run(runId.toString());
            store.markFinished(runId, stateOf(report.verdict()), Instant.now(), objectMapper.writeValueAsString(report));
            log.info("Suite run {} finished with verdict {}", runId, report.verdict());
        } catch (RuntimeException e) {
            log.error("Suite run {} could not be completed", runId, e);
            store.markFinished(runId, SuiteRunState.FAILED,Instant.now(), null);
        }
    }

    private SuiteRunState stateOf(Verdict verdict) {
        return switch (verdict) {
            case PASSED -> SuiteRunState.PASSED;
            case FAILED -> SuiteRunState.FAILED;
            case SKIPPED -> SuiteRunState.SKIPPED;
        };
    }
}
