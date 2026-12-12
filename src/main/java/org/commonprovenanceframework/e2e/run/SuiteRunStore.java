package org.commonprovenanceframework.e2e.run;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.commonprovenanceframework.e2e.run.model.SuiteRun;
import org.commonprovenanceframework.e2e.run.model.SuiteRunState;
import org.springframework.data.domain.Page;

/**
 * Saves suite runs, so that a trigger, its run and its report survive a restart.
 */
public interface SuiteRunStore {

    /**
     * Saves a run that waits to be started.
     *
     * @param id          the identifier that the caller uses to ask for the run
     * @param triggeredAt when the trigger arrived
     * @param revision    the deployed revision that the run tests, null for a manual trigger
     * @param deployment  the deployment record as text, null for a manual trigger
     * @return the saved run
     */
    SuiteRun createPending(UUID id, Instant triggeredAt, String revision, String deployment);

    /**
     * @return the run that waits to start, empty when no trigger is waiting
     */
    Optional<SuiteRun> findPending();

    /**
     * @param revision the deployed revision
     * @return the latest run started for that revision, empty when there is none
     */
    Optional<SuiteRun> findByRevision(String revision);

    /**
     * @param id the run identifier
     * @return the run, empty when the identifier is unknown
     */
    Optional<SuiteRun> findById(UUID id);

    Page<SuiteRun> findLatest(int page, int size);

    /**
     * Marks a run as running.
     *
     * @param id        the run identifier
     * @param startedAt when the run started
     */
    void markRunning(UUID id, Instant startedAt);

    /**
     * Saves the verdict and the report of a finished run. A run that has already finished keeps its state.
     *
     * @param id         the run identifier
     * @param state      the final state
     * @param finishedAt when the run ended
     * @param report     the report as text, null when the run produced none
     */
    void markFinished(UUID id, SuiteRunState state, Instant finishedAt, String report);

    /**
     * Stops the runs that a previous instance left running.
     *
     * @param finishedAt when the runs were stopped
     * @return how many runs were stopped
     */
    int abortRunning(Instant finishedAt);
}
