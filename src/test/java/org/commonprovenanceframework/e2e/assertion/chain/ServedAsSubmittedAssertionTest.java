package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.SubmittedComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.SubmissionLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.model.GraphComparison;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ServedAsSubmittedAssertionTest {

    private static final String SECOND_VERSION_ID = "solo-head-1a2b-v2";
    private static final String SUBMITTED_GRAPH = "eyJhIjoxfQ==";
    private static final ServedAsSubmittedAssertion.Arguments SECOND_VERSION = new ServedAsSubmittedAssertion.Arguments("solo-head", 2);

    private final SubmittedComponentLookup submissions = mock(SubmittedComponentLookup.class);
    private final ProvenanceStoreReader store = mock(ProvenanceStoreReader.class);
    private final ServedAsSubmittedAssertion assertion = new ServedAsSubmittedAssertion(submissions, store);

    private final ComponentBinding headBinding = binding("solo-head")
            .versionIds("solo-head-1a2b", SECOND_VERSION_ID)
            .build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @BeforeEach
    void secondVersionWasSubmitted() {
        when(submissions.version("solo-head", SECOND_VERSION_ID, context)).thenReturn(new SubmissionLookup.Found(
                headBinding, SECOND_VERSION_ID, SUBMITTED_GRAPH, storedComponent(SECOND_VERSION_ID).build()));
    }

    @Test
    void assertThat_storeServesIdenticalBytes_passes() {
        when(store.compareWithServed(headBinding.controllerId(), SECOND_VERSION_ID, SUBMITTED_GRAPH))
                .thenReturn(Optional.of(new GraphComparison(true, List.of(), List.of())));

        AssertionOutcome outcome = assertion.assertThat(SECOND_VERSION, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_storeServesTheSameStatementsReserialized_passes() {
        when(store.compareWithServed(headBinding.controllerId(), SECOND_VERSION_ID, SUBMITTED_GRAPH))
                .thenReturn(Optional.of(new GraphComparison(false, List.of(), List.of())));

        AssertionOutcome outcome = assertion.assertThat(SECOND_VERSION, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_storeServesAChangedAttributeValue_fails() {
        when(store.compareWithServed(headBinding.controllerId(), SECOND_VERSION_ID, SUBMITTED_GRAPH))
                .thenReturn(Optional.of(new GraphComparison(false,
                        List.of("entity https://example.org/entity1 ex:note=before"),
                        List.of("entity https://example.org/entity1 ex:note=after"))));

        AssertionOutcome outcome = assertion.assertThat(SECOND_VERSION, context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }
}
