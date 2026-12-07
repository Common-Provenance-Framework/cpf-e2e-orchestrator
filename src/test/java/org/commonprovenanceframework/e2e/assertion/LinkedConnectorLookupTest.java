package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.ConnectorLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.scenario.chain.ConnectorAllocation;
import org.commonprovenanceframework.e2e.store.model.EdgeKind;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;
import org.commonprovenanceframework.e2e.store.model.StoredEdge;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.REFERENCED_BUNDLE_ID;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.commonprovenanceframework.e2e.support.StoredConnectorBuilder.connector;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LinkedConnectorLookupTest {

    private final StoredComponentLookup storedComponents = mock(StoredComponentLookup.class);
    private final LinkedConnectorLookup lookup = new LinkedConnectorLookup(storedComponents, new ConnectorAllocation());

    private final ComponentBinding precursorBinding = binding("precursor").connectorIds("precursor-connector").build();
    private final ComponentBinding successorBinding = binding("successor").build();

    @Test
    void backward_successorCarriesTheAllocatedConnector_findsIt() {
        AssertionContext context = assertionContext("single-link", precursorBinding, successorBinding);
        StoredConnector receivedConnector = connector("precursor-connector").build();
        StoredComponent servedSuccessor = storedComponent(successorBinding.bundleId())
                .backwardConnectors(receivedConnector)
                .build();
        when(storedComponents.traversalInformation("successor", context))
                .thenReturn(new ComponentLookup.Found(successorBinding, servedSuccessor));

        ConnectorLookup result = lookup.backward("successor", "precursor", context);

        assertThat(result).isEqualTo(new ConnectorLookup.Found(
                precursorBinding, "precursor-connector", servedSuccessor, receivedConnector));
    }

    @Test
    void backward_successorLacksTheAllocatedConnector_fails() {
        AssertionContext context = assertionContext("single-link", precursorBinding, successorBinding);
        StoredComponent servedSuccessor = storedComponent(successorBinding.bundleId())
                .backwardConnectors(connector("unrelated-connector").build())
                .build();
        when(storedComponents.traversalInformation("successor", context))
                .thenReturn(new ComponentLookup.Found(successorBinding, servedSuccessor));

        ConnectorLookup result = lookup.backward("successor", "precursor", context);

        assertThat(result).isInstanceOf(ConnectorLookup.Unavailable.class);
    }

    @Test
    void backward_precursorHasNoBinding_failsWithoutReading() {
        AssertionContext context = assertionContext("single-link", successorBinding);

        ConnectorLookup result = lookup.backward("successor", "precursor", context);

        assertThat(result).isInstanceOf(ConnectorLookup.Unavailable.class);
        verifyNoInteractions(storedComponents);
    }

    @Test
    void backward_precursorRecordsNoConnectorForTheSuccessor_failsWithoutReading() {
        ComponentBinding precursorWithoutConnectors = binding("precursor").build();
        AssertionContext context = assertionContext("single-link", precursorWithoutConnectors, successorBinding);

        ConnectorLookup result = lookup.backward("successor", "precursor", context);

        assertThat(result).isInstanceOf(ConnectorLookup.Unavailable.class);
        verifyNoInteractions(storedComponents);
    }

    @Test
    void backward_successorUnavailable_returnsItsOutcomeUnchanged() {
        AssertionContext context = assertionContext("single-link", precursorBinding, successorBinding);
        AssertionOutcome successorUnavailable = AssertionOutcome.failed("successor served", "nothing served",
                "The store did not serve the successor.");
        when(storedComponents.traversalInformation("successor", context))
                .thenReturn(new ComponentLookup.Unavailable(successorUnavailable));

        ConnectorLookup result = lookup.backward("successor", "precursor", context);

        assertThat(result).isEqualTo(new ConnectorLookup.Unavailable(successorUnavailable));
    }

    @Test
    void forwardLink_latestPrecursorVersionLinksToTheSuccessor_findsIt() {
        AssertionContext context = assertionContext("single-link", precursorBinding, successorBinding);
        StoredConnector forwardLink = connector("precursor-forward-link")
                .attribute(REFERENCED_BUNDLE_ID, successorBinding.bundleId())
                .build();
        StoredComponent latestPrecursorVersion = storedComponent("precursor-1a2b-v2")
                .edges(new StoredEdge(EdgeKind.SPECIALIZATION_OF, "precursor-forward-link", "precursor-connector"))
                .specForwardConnectors(forwardLink)
                .build();
        when(storedComponents.latestTraversalInformation("precursor", context))
                .thenReturn(new ComponentLookup.Found(precursorBinding, latestPrecursorVersion));

        ConnectorLookup result = lookup.forwardLink("successor", "precursor", context);

        assertThat(result).isEqualTo(new ConnectorLookup.Found(
                successorBinding, "precursor-connector", latestPrecursorVersion, forwardLink));
    }

    @Test
    void forwardLink_latestPrecursorVersionLinksToAnotherComponent_fails() {
        AssertionContext context = assertionContext("single-link", precursorBinding, successorBinding);
        StoredConnector forwardLink = connector("precursor-forward-link")
                .attribute(REFERENCED_BUNDLE_ID, "other-1a2b")
                .build();
        StoredComponent latestPrecursorVersion = storedComponent("precursor-1a2b-v2")
                .edges(new StoredEdge(EdgeKind.SPECIALIZATION_OF, "precursor-forward-link", "precursor-connector"))
                .specForwardConnectors(forwardLink)
                .build();
        when(storedComponents.latestTraversalInformation("precursor", context))
                .thenReturn(new ComponentLookup.Found(precursorBinding, latestPrecursorVersion));

        ConnectorLookup result = lookup.forwardLink("successor", "precursor", context);

        assertThat(result).isInstanceOf(ConnectorLookup.Unavailable.class);
    }
}
