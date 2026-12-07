package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.LinkedConnectorLookup;
import org.commonprovenanceframework.e2e.assertion.SubmittedComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ConnectorLookup;
import org.commonprovenanceframework.e2e.assertion.model.SubmissionLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.PROVENANCE_SERVICE_URI;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.commonprovenanceframework.e2e.support.StoredConnectorBuilder.connector;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ForwardLinkServiceResolvesAssertionTest {

    private static final ForwardLinkAssertion.Arguments SUCCESSOR_FROM_PRECURSOR =
            new ForwardLinkAssertion.Arguments("successor", "precursor");
    private static final String SERVICE = "http://store-b/documents/";
    private static final String SUCCESSOR_IDENTIFIER = "http://store-b/documents/successor-1a2b";

    private final LinkedConnectorLookup connectors = mock(LinkedConnectorLookup.class);
    private final SubmittedComponentLookup submissions = mock(SubmittedComponentLookup.class);
    private final ProvenanceStoreReader store = mock(ProvenanceStoreReader.class);
    private final ForwardLinkServiceResolvesAssertion assertion =
            new ForwardLinkServiceResolvesAssertion(connectors, submissions, store);

    private final ComponentBinding successorBinding = binding("successor").build();
    private final AssertionContext context = assertionContext("single-link", successorBinding);

    @BeforeEach
    void forwardLinkNamesTheServiceAndSuccessorWasSubmitted() {
        StoredConnector forwardLink = connector("precursor-forward-link").attribute(PROVENANCE_SERVICE_URI, SERVICE).build();
        StoredComponent latestPrecursorVersion = storedComponent("precursor-1a2b").specForwardConnectors(forwardLink).build();
        when(connectors.forwardLink("successor", "precursor", context)).thenReturn(new ConnectorLookup.Found(
                successorBinding, "precursor-connector", latestPrecursorVersion, forwardLink));
        StoredComponent submittedSuccessor = storedComponent(successorBinding.bundleId())
                .bundleUri(SUCCESSOR_IDENTIFIER)
                .build();
        when(submissions.identifiedVersion(eq("successor"), eq(successorBinding.bundleId()), anyString(), eq(context)))
                .thenReturn(new SubmissionLookup.Found(
                        successorBinding, successorBinding.bundleId(), "e30=", submittedSuccessor));
    }

    @Test
    void assertThat_serviceServesTheSubmittedSuccessor_passes() {
        StoredComponent servedSuccessor = storedComponent(successorBinding.bundleId())
                .bundleUri(SUCCESSOR_IDENTIFIER)
                .build();
        when(store.readComponentAt(SUCCESSOR_IDENTIFIER)).thenReturn(Optional.of(servedSuccessor));

        AssertionOutcome outcome = assertion.assertThat(SUCCESSOR_FROM_PRECURSOR, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_serviceServesNothing_fails() {
        when(store.readComponentAt(SUCCESSOR_IDENTIFIER)).thenReturn(Optional.empty());

        AssertionOutcome outcome = assertion.assertThat(SUCCESSOR_FROM_PRECURSOR, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    @Test
    void assertThat_serviceServesAnotherComponent_fails() {
        StoredComponent servedOtherComponent = storedComponent("other-1a2b")
                .bundleUri("http://store-b/documents/other-1a2b")
                .build();
        when(store.readComponentAt(SUCCESSOR_IDENTIFIER)).thenReturn(Optional.of(servedOtherComponent));

        AssertionOutcome outcome = assertion.assertThat(SUCCESSOR_FROM_PRECURSOR, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }
}
