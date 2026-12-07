package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.commonprovenanceframework.e2e.support.StoredConnectorBuilder.connector;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ForwardConnectorAssertionTest {

    private final StoredComponentLookup storedComponents = mock(StoredComponentLookup.class);
    private final ForwardConnectorAssertion assertion = new ForwardConnectorAssertion(storedComponents);

    private final ComponentBinding headBinding = binding("solo-head").connectorIds("forward-connector-1").build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @Test
    void assertThat_headServesTheOneRequestedConnector_passes() {
        StoredComponent servedHead = storedComponent(headBinding.bundleId())
                .forwardConnectors(connector("forward-connector-1").build())
                .build();
        when(storedComponents.traversalInformation("solo-head", context))
                .thenReturn(new ComponentLookup.Found(headBinding, servedHead));

        AssertionOutcome outcome = assertion.assertThat(new ForwardConnectorAssertion.Arguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_headServesMoreConnectorsThanRequested_fails() {
        StoredComponent servedHead = storedComponent(headBinding.bundleId())
                .forwardConnectors(connector("forward-connector-1").build(), connector("forward-connector-2").build())
                .build();
        when(storedComponents.traversalInformation("solo-head", context))
                .thenReturn(new ComponentLookup.Found(headBinding, servedHead));

        AssertionOutcome outcome = assertion.assertThat(new ForwardConnectorAssertion.Arguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }
}
