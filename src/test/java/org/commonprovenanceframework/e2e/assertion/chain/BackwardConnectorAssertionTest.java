package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.ConnectorReferenceCheck;
import org.commonprovenanceframework.e2e.assertion.LinkedConnectorLookup;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.scenario.chain.ConnectorAllocation;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.commonprovenanceframework.e2e.support.StoredConnectorBuilder.connector;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BackwardConnectorAssertionTest {

    private static final BackwardConnectorAssertion.Arguments SUCCESSOR_FROM_PRECURSOR =
            new BackwardConnectorAssertion.Arguments("successor", "precursor");

    private final StoredComponentLookup storedComponents = mock(StoredComponentLookup.class);
    private final ConnectorReferenceCheck referenceCheck = mock(ConnectorReferenceCheck.class);
    private final BackwardConnectorAssertion assertion = new BackwardConnectorAssertion(
            new LinkedConnectorLookup(storedComponents, new ConnectorAllocation()), referenceCheck);

    private final ComponentBinding precursorBinding = binding("precursor").connectorIds("precursor-connector").build();
    private final ComponentBinding successorBinding = binding("successor").build();
    private final AssertionContext context = assertionContext("single-link", precursorBinding, successorBinding);

    @Test
    void assertThat_successorCarriesTheReceivedConnector_returnsTheReferenceCheckOutcome() {
        StoredConnector receivedConnector = connector("precursor-connector").build();
        StoredComponent servedSuccessor = storedComponent(successorBinding.bundleId())
                .backwardConnectors(receivedConnector)
                .build();
        AssertionOutcome referenceCheckOutcome = AssertionOutcome.passed("references checked");
        when(storedComponents.traversalInformation("successor", context))
                .thenReturn(new ComponentLookup.Found(successorBinding, servedSuccessor));
        when(referenceCheck.check(anyString(), eq(receivedConnector), eq(precursorBinding), eq(context)))
                .thenReturn(referenceCheckOutcome);

        AssertionOutcome outcome = assertion.assertThat(SUCCESSOR_FROM_PRECURSOR, context);

        assertThat(outcome).isSameAs(referenceCheckOutcome);
    }

    @Test
    void assertThat_successorLacksTheReceivedConnector_fails() {
        StoredComponent servedSuccessor = storedComponent(successorBinding.bundleId())
                .backwardConnectors(connector("unrelated-connector").build())
                .build();
        when(storedComponents.traversalInformation("successor", context))
                .thenReturn(new ComponentLookup.Found(successorBinding, servedSuccessor));

        AssertionOutcome outcome = assertion.assertThat(SUCCESSOR_FROM_PRECURSOR, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
        verifyNoInteractions(referenceCheck);
    }
}
