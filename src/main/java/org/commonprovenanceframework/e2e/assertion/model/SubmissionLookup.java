package org.commonprovenanceframework.e2e.assertion.model;

import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;

/**
 * The result of finding the graph that org-sim recorded as submitted for a version of a scenario component.
 */
public sealed interface SubmissionLookup {

    /**
     * A submission was recorded for the version and its graph could be read.
     *
     * @param binding   what ingestion recorded for the component
     * @param versionId the version identifier, exactly as the binding has it
     * @param graph     the base64 graph text that org-sim recorded as sent, unchanged
     * @param component the submitted graph, read in the same way as a served component
     */
    record Found(ComponentBinding binding, String versionId, String graph, StoredComponent component)
            implements SubmissionLookup {
    }

    /**
     * The submitted graph could not be read. The check reports this outcome unchanged.
     *
     * @param outcome why the submitted graph could not be read
     */
    record Unavailable(AssertionOutcome outcome) implements SubmissionLookup {
    }
}
