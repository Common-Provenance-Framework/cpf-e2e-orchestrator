package org.commonprovenanceframework.e2e.assertion.model;

import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;

/**
 * The result of finding the connector that links a scenario component to another one, in the component that
 * the Store serves.
 */
public sealed interface ConnectorLookup {

    /**
     * The connector was found in the served component.
     *
     * @param referenced  what ingestion recorded for the component that the connector points to
     * @param allocatedId the identifier of the connector that the allocation gives to this link
     * @param carrier     the served component that has the connector
     * @param connector   the connector that was found
     */
    record Found(ComponentBinding referenced, String allocatedId, StoredComponent carrier,
                 StoredConnector connector) implements ConnectorLookup {
    }

    /**
     * The connector could not be found. The check reports this outcome unchanged.
     *
     * @param outcome why the connector could not be found
     */
    record Unavailable(AssertionOutcome outcome) implements ConnectorLookup {
    }
}
