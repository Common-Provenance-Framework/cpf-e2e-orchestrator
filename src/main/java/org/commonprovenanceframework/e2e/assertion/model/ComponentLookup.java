package org.commonprovenanceframework.e2e.assertion.model;

import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;

/**
 * The result of reading the traversal information of a scenario component from the Store.
 */
public sealed interface ComponentLookup {

    /**
     * The component was finalized and the Store served it.
     *
     * @param binding   what ingestion recorded for the component
     * @param component the traversal information that the Store served
     */
    record Found(ComponentBinding binding, StoredComponent component) implements ComponentLookup {
    }

    /**
     * The component could not be read. The check reports this outcome unchanged.
     *
     * @param outcome why the component could not be read
     */
    record Unavailable(AssertionOutcome outcome) implements ComponentLookup {
    }
}
