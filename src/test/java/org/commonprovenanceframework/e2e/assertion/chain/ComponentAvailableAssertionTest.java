package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.SubmittedComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.SubmissionLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ComponentAvailableAssertionTest {

    private static final String SUBMITTED_IDENTIFIER = "http://store-a/documents/solo-head-1a2b";

    private final SubmittedComponentLookup submissions = mock(SubmittedComponentLookup.class);
    private final ProvenanceStoreReader store = mock(ProvenanceStoreReader.class);
    private final ComponentAvailableAssertion assertion = new ComponentAvailableAssertion(submissions, store);

    private final ComponentBinding headBinding = binding("solo-head").build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @Test
    void assertThat_storeServesTheSubmittedIdentifier_passes() {
        givenHeadSubmittedUnder(SUBMITTED_IDENTIFIER);
        StoredComponent servedHead = storedComponent(headBinding.bundleId()).bundleUri(SUBMITTED_IDENTIFIER).build();
        when(store.readComponent(headBinding.controllerId(), headBinding.bundleId()))
                .thenReturn(Optional.of(servedHead));

        AssertionOutcome outcome = assertion.assertThat(new ComponentAvailableAssertion.Arguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_storeServesNothing_fails() {
        givenHeadSubmittedUnder(SUBMITTED_IDENTIFIER);
        when(store.readComponent(headBinding.controllerId(), headBinding.bundleId())).thenReturn(Optional.empty());

        AssertionOutcome outcome = assertion.assertThat(new ComponentAvailableAssertion.Arguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    @Test
    void assertThat_storeServesTheSameLocalPartInAnotherNamespace_fails() {
        givenHeadSubmittedUnder(SUBMITTED_IDENTIFIER);
        StoredComponent servedHead = storedComponent(headBinding.bundleId())
                .bundleUri("http://store-b/documents/solo-head-1a2b")
                .build();
        when(store.readComponent(headBinding.controllerId(), headBinding.bundleId()))
                .thenReturn(Optional.of(servedHead));

        AssertionOutcome outcome = assertion.assertThat(new ComponentAvailableAssertion.Arguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    private void givenHeadSubmittedUnder(String identifier) {
        StoredComponent submittedHead = storedComponent(headBinding.bundleId()).bundleUri(identifier).build();
        when(submissions.identifiedVersion(eq("solo-head"), eq(headBinding.bundleId()), anyString(), eq(context)))
                .thenReturn(new SubmissionLookup.Found(headBinding, headBinding.bundleId(), "e30=", submittedHead));
    }
}
