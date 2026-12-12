package org.commonprovenanceframework.e2e.run.repository;

import org.commonprovenanceframework.e2e.run.model.SuiteRun;
import org.commonprovenanceframework.e2e.run.model.SuiteRunState;
import org.commonprovenanceframework.e2e.run.SuiteRunStore;
import org.commonprovenanceframework.e2e.run.repository.entity.SuiteRunEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class JpaSuiteRunStore implements SuiteRunStore {

    private final SuiteRunRepository runs;

    @Override
    @Transactional
    public SuiteRun createPending(UUID id, Instant triggeredAt, String revision, String deployment) {
        return runs.save(new SuiteRunEntity(id, triggeredAt, revision, deployment)).toSuiteRun();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SuiteRun> findPending() {
        return runs.findFirstByStateOrderByTriggeredAtAsc(SuiteRunState.PENDING)
                .map(SuiteRunEntity::toSuiteRun);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SuiteRun> findByRevision(String revision) {
        return runs.findFirstByRevisionOrderByTriggeredAtDesc(revision).map(SuiteRunEntity::toSuiteRun);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SuiteRun> findById(UUID id) {
        return runs.findById(id).map(SuiteRunEntity::toSuiteRun);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SuiteRun> findLatest(int page, int size) {
        return runs.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "triggeredAt")))
                .map(SuiteRunEntity::toSuiteRun);
    }

    @Override
    @Transactional
    public void markRunning(UUID id, Instant startedAt) {
        runs.findById(id).ifPresent(run -> run.start(startedAt));
    }

    @Override
    @Transactional
    public void markFinished(UUID id, SuiteRunState state, Instant finishedAt, String report) {
        runs.findById(id).ifPresent(run -> run.finish(state, finishedAt, report));
    }

    @Override
    @Transactional
    public int abortRunning(Instant finishedAt) {
        List<SuiteRunEntity> interrupted = runs.findByState(SuiteRunState.RUNNING);
        interrupted.forEach(run -> run.finish(SuiteRunState.ABORTED, finishedAt, null));
        return interrupted.size();
    }
}
