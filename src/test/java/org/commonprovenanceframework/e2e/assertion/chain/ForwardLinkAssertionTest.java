package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.LinkedConnectorLookup;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.scenario.chain.ConnectorAllocation;
import org.commonprovenanceframework.e2e.store.model.EdgeKind;
import org.commonprovenanceframework.e2e.store.model.NodeKind;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;
import org.commonprovenanceframework.e2e.store.model.StoredEdge;
import org.commonprovenanceframework.e2e.store.model.StoredNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.HASH_ALGORITHM;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.PROVENANCE_SERVICE_URI;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.REFERENCED_BUNDLE_HASH_VALUE;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.REFERENCED_BUNDLE_ID;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.REFERENCED_BUNDLE_SPEC_VERSION;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.REFERENCED_META_BUNDLE_ID;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.REFERENCED_META_BUNDLE_SPEC_VERSION;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.commonprovenanceframework.e2e.support.StoredConnectorBuilder.connector;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ForwardLinkAssertionTest {

    private static final ForwardLinkAssertion.Arguments SUCCESSOR_FROM_PRECURSOR =
            new ForwardLinkAssertion.Arguments("successor", "precursor");
    private static final String SUCCESSOR_META_COMPONENT = "http://store/ns/successor-meta";

    private final StoredComponentLookup storedComponents = mock(StoredComponentLookup.class);
    private final ForwardLinkAssertion assertion = new ForwardLinkAssertion(
            storedComponents, new LinkedConnectorLookup(storedComponents, new ConnectorAllocation()));

    private final ComponentBinding precursorBinding = binding("precursor").connectorIds("precursor-connector").build();
    private final ComponentBinding successorBinding = binding("successor").build();
    private final AssertionContext context = assertionContext("single-link", precursorBinding, successorBinding);

    @BeforeEach
    void successorNamesItsMetaComponent() {
        StoredComponent servedSuccessor = storedComponent(successorBinding.bundleId())
                .mainActivities(connector("successor-main-activity")
                        .reference(REFERENCED_META_BUNDLE_ID, SUCCESSOR_META_COMPONENT)
                        .build())
                .build();
        when(storedComponents.traversalInformation("successor", context))
                .thenReturn(new ComponentLookup.Found(successorBinding, servedSuccessor));
    }

    @Test
    void assertThat_forwardLinkCarriesEveryMandatoryAttribute_passes() {
        StoredConnector forwardLink = connector("precursor-forward-link")
                .attribute(REFERENCED_BUNDLE_ID, successorBinding.bundleId())
                .attribute(REFERENCED_META_BUNDLE_ID, SUCCESSOR_META_COMPONENT)
                .attribute(REFERENCED_BUNDLE_SPEC_VERSION, "1.0")
                .attribute(REFERENCED_META_BUNDLE_SPEC_VERSION, "1.0")
                .attribute(REFERENCED_BUNDLE_HASH_VALUE, "0000")
                .attribute(HASH_ALGORITHM, "SHA256")
                .attribute(PROVENANCE_SERVICE_URI, "http://store-b/")
                .reference(REFERENCED_META_BUNDLE_ID, SUCCESSOR_META_COMPONENT)
                .build();
        givenLatestPrecursorVersionLinkingThrough(forwardLink);

        AssertionOutcome outcome = assertion.assertThat(SUCCESSOR_FROM_PRECURSOR, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_forwardLinkLacksProvenanceServiceUri_fails() {
        StoredConnector forwardLink = connector("precursor-forward-link")
                .attribute(REFERENCED_BUNDLE_ID, successorBinding.bundleId())
                .attribute(REFERENCED_META_BUNDLE_ID, SUCCESSOR_META_COMPONENT)
                .attribute(REFERENCED_BUNDLE_SPEC_VERSION, "1.0")
                .attribute(REFERENCED_META_BUNDLE_SPEC_VERSION, "1.0")
                .attribute(REFERENCED_BUNDLE_HASH_VALUE, "0000")
                .attribute(HASH_ALGORITHM, "SHA256")
                .reference(REFERENCED_META_BUNDLE_ID, SUCCESSOR_META_COMPONENT)
                .build();
        givenLatestPrecursorVersionLinkingThrough(forwardLink);

        AssertionOutcome outcome = assertion.assertThat(SUCCESSOR_FROM_PRECURSOR, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    private void givenLatestPrecursorVersionLinkingThrough(StoredConnector forwardLink) {
        StoredComponent latestPrecursorVersion = storedComponent(precursorBinding.bundleId())
                .nodes(new StoredNode("successor-agent", Set.of(NodeKind.AGENT), Set.of("receiverAgent"), Map.of()))
                .edges(new StoredEdge(EdgeKind.SPECIALIZATION_OF, forwardLink.id(), "precursor-connector"),
                        new StoredEdge(EdgeKind.WAS_ATTRIBUTED_TO, forwardLink.id(), "successor-agent"))
                .specForwardConnectors(forwardLink)
                .build();
        when(storedComponents.latestTraversalInformation("precursor", context))
                .thenReturn(new ComponentLookup.Found(precursorBinding, latestPrecursorVersion));
    }
}
