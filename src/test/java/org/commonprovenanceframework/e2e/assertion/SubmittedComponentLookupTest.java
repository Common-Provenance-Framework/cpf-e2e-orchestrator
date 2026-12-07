package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.SubmissionLookup;
import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SubmittedComponentLookupTest {

    private static final String FIRST_VERSION_ID = "solo-head-1a2b";
    private static final String SECOND_VERSION_ID = "solo-head-1a2b-v2";
    private static final String SUBMITTED_GRAPH = "eyJhIjoxfQ==";

    private final ProvenanceStoreReader store = mock(ProvenanceStoreReader.class);
    private final SubmittedComponentLookup lookup = new SubmittedComponentLookup(store);

    private final ComponentBinding headBinding = binding("solo-head")
            .versionIds(FIRST_VERSION_ID, SECOND_VERSION_ID)
            .submission(FIRST_VERSION_ID, new SubmissionDto("storage:solo-head-1a2b", SUBMITTED_GRAPH, 201, null))
            .build();

    @Test
    void version_submissionRecordedForTheVersion_returnsItParsed() {
        AssertionContext context = assertionContext("single-head", headBinding);
        StoredComponent parsedSubmission = storedComponent(FIRST_VERSION_ID).build();
        when(store.parseComponent(FIRST_VERSION_ID, SUBMITTED_GRAPH)).thenReturn(parsedSubmission);

        SubmissionLookup result = lookup.version("solo-head", FIRST_VERSION_ID, context);

        assertThat(result).isEqualTo(
                new SubmissionLookup.Found(headBinding, FIRST_VERSION_ID, SUBMITTED_GRAPH, parsedSubmission));
    }

    @Test
    void version_noSubmissionRecordedForTheVersion_failsWithoutParsing() {
        AssertionContext context = assertionContext("single-head", headBinding);

        SubmissionLookup result = lookup.version("solo-head", SECOND_VERSION_ID, context);

        assertThat(result).isInstanceOf(SubmissionLookup.Unavailable.class);
        verifyNoInteractions(store);
    }

    @Test
    void version_componentHasNoBinding_failsWithoutParsing() {
        AssertionContext context = assertionContext("single-head");

        SubmissionLookup result = lookup.version("solo-head", FIRST_VERSION_ID, context);

        assertThat(result).isInstanceOf(SubmissionLookup.Unavailable.class);
        verifyNoInteractions(store);
    }

    @Test
    void identifiedVersion_submittedGraphDeclaresAnIdentifier_returnsIt() {
        AssertionContext context = assertionContext("single-head", headBinding);
        StoredComponent parsedSubmission = storedComponent(FIRST_VERSION_ID).bundleUri("storage:solo-head-1a2b").build();
        when(store.parseComponent(FIRST_VERSION_ID, SUBMITTED_GRAPH)).thenReturn(parsedSubmission);

        SubmissionLookup result = lookup.identifiedVersion("solo-head", FIRST_VERSION_ID, "compare", context);

        assertThat(result).isEqualTo(
                new SubmissionLookup.Found(headBinding, FIRST_VERSION_ID, SUBMITTED_GRAPH, parsedSubmission));
    }

    @Test
    void identifiedVersion_submittedGraphDeclaresNoIdentifier_fails() {
        AssertionContext context = assertionContext("single-head", headBinding);
        String noDeclaredIdentifier = null;
        StoredComponent parsedSubmission = storedComponent(FIRST_VERSION_ID).bundleUri(noDeclaredIdentifier).build();
        when(store.parseComponent(FIRST_VERSION_ID, SUBMITTED_GRAPH)).thenReturn(parsedSubmission);

        SubmissionLookup result = lookup.identifiedVersion("solo-head", FIRST_VERSION_ID, "compare", context);

        assertThat(result).isInstanceOf(SubmissionLookup.Unavailable.class);
    }
}
