package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.model.NodeKind;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredNode;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DescribedObjectsAssertionTest {

    private static final String PATIENT_IDENTIFIER = "sample-acquisition-1-Patient-1-1a2b";

    private final StoredComponentLookup storedComponents = mock(StoredComponentLookup.class);
    private final DescribedObjectsAssertion assertion = new DescribedObjectsAssertion(storedComponents);

    private final ComponentBinding acquisitionBinding = binding("sample-acquisition-1")
            .describedObjectIds(PATIENT_IDENTIFIER)
            .build();

    @Test
    void assertThat_entityCarriesTheRecordedIdentifier_passes() {
        AssertionContext context = assertionContext("three-party-chain", acquisitionBinding);
        StoredComponent latestAcquisition = storedComponent(acquisitionBinding.bundleId())
                .nodes(entityWithExternalId("patient", PATIENT_IDENTIFIER))
                .build();
        when(storedComponents.latestRecorded("sample-acquisition-1", context))
                .thenReturn(new ComponentLookup.Found(acquisitionBinding, latestAcquisition));

        AssertionOutcome outcome = assertion.assertThat(new DescribedObjectsAssertion.Arguments("sample-acquisition-1"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_noNodeCarriesTheRecordedIdentifier_fails() {
        AssertionContext context = assertionContext("three-party-chain", acquisitionBinding);
        StoredComponent latestAcquisition = storedComponent(acquisitionBinding.bundleId())
                .nodes(entityWithExternalId("patient", "unrelated-identifier"))
                .build();
        when(storedComponents.latestRecorded("sample-acquisition-1", context))
                .thenReturn(new ComponentLookup.Found(acquisitionBinding, latestAcquisition));

        AssertionOutcome outcome = assertion.assertThat(new DescribedObjectsAssertion.Arguments("sample-acquisition-1"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    @Test
    void assertThat_componentDeclaresNoDescribedObject_skipsWithoutReading() {
        AssertionContext context = assertionContext("single-head");

        AssertionOutcome outcome = assertion.assertThat(new DescribedObjectsAssertion.Arguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Skipped.class);
        verifyNoInteractions(storedComponents);
    }

    private static StoredNode entityWithExternalId(String id, String externalId) {
        return new StoredNode(id, Set.of(NodeKind.ENTITY), Set.of(), Map.of("externalId", Set.of(externalId)));
    }
}
