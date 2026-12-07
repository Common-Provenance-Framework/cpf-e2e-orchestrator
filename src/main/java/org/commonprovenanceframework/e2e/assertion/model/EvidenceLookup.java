package org.commonprovenanceframework.e2e.assertion.model;

import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;

/**
 * The result of reading a scenario component and its non-repudiation evidence from the provenance processor.
 */
public sealed interface EvidenceLookup {

    record Found(ComponentBinding binding, ServedComponent component) implements EvidenceLookup {
    }

    record Unavailable(AssertionOutcome outcome) implements EvidenceLookup {
    }
}
