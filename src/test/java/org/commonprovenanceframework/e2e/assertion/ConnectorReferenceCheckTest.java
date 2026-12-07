package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.HASH_ALGORITHM;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.REFERENCED_BUNDLE_HASH_VALUE;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.REFERENCED_BUNDLE_ID;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.REFERENCED_META_BUNDLE_ID;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.commonprovenanceframework.e2e.support.StoredConnectorBuilder.connector;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ConnectorReferenceCheckTest {

    private static final String CALLER_EXPECTED = "the connector the caller checks";
    private static final String PRECURSOR_META_COMPONENT = "http://store/ns/precursor-meta";

    private final StoredComponentLookup storedComponents = mock(StoredComponentLookup.class);
    private final ConnectorReferenceCheck referenceCheck = new ConnectorReferenceCheck(storedComponents);

    private final ComponentBinding precursorBinding = binding("precursor").connectorIds("precursor-connector").build();
    private final AssertionContext context = assertionContext("single-link", precursorBinding);

    @BeforeEach
    void precursorNamesItsMetaComponent() {
        StoredComponent servedPrecursor = storedComponent(precursorBinding.bundleId())
                .mainActivities(connector("precursor-main-activity")
                        .reference(REFERENCED_META_BUNDLE_ID, PRECURSOR_META_COMPONENT)
                        .build())
                .build();
        when(storedComponents.traversalInformation("precursor", context))
                .thenReturn(new ComponentLookup.Found(precursorBinding, servedPrecursor));
    }

    @Test
    void check_connectorReferencesThePrecursorAndItsMetaComponent_passes() {
        StoredConnector backwardConnector = connector("precursor-connector")
                .attribute(REFERENCED_BUNDLE_ID, precursorBinding.bundleId())
                .attribute(REFERENCED_BUNDLE_HASH_VALUE, "0000")
                .attribute(HASH_ALGORITHM, "SHA256")
                .reference(REFERENCED_META_BUNDLE_ID, PRECURSOR_META_COMPONENT)
                .build();

        AssertionOutcome outcome = referenceCheck.check(CALLER_EXPECTED, backwardConnector, precursorBinding, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void check_connectorReferencesAnotherComponent_fails() {
        StoredConnector backwardConnector = connector("precursor-connector")
                .attribute(REFERENCED_BUNDLE_ID, "other-1a2b")
                .attribute(REFERENCED_BUNDLE_HASH_VALUE, "0000")
                .attribute(HASH_ALGORITHM, "SHA256")
                .reference(REFERENCED_META_BUNDLE_ID, PRECURSOR_META_COMPONENT)
                .build();

        AssertionOutcome outcome = referenceCheck.check(CALLER_EXPECTED, backwardConnector, precursorBinding, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    @Test
    void check_connectorReferencesAnotherMetaComponent_fails() {
        StoredConnector backwardConnector = connector("precursor-connector")
                .attribute(REFERENCED_BUNDLE_ID, precursorBinding.bundleId())
                .attribute(REFERENCED_BUNDLE_HASH_VALUE, "0000")
                .attribute(HASH_ALGORITHM, "SHA256")
                .reference(REFERENCED_META_BUNDLE_ID, "http://store/ns/other-meta")
                .build();

        AssertionOutcome outcome = referenceCheck.check(CALLER_EXPECTED, backwardConnector, precursorBinding, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }
}
