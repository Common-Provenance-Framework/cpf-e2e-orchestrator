package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.SubmittedComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.assertion.model.SubmissionLookup;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.NonRepudiationEvidenceBuilder.evidence;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EvidenceSubjectAssertionTest {

    private static final String SUBMITTED_IDENTIFIER = "http://store/documents/solo-head-1a2b";

    private final NonRepudiationLookup nonRepudiation = mock(NonRepudiationLookup.class);
    private final SubmittedComponentLookup submissions = mock(SubmittedComponentLookup.class);
    private final EvidenceSubjectAssertion assertion = new EvidenceSubjectAssertion(nonRepudiation, submissions);

    private final ComponentBinding headBinding = binding("solo-head").build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @BeforeEach
    void headWasSubmittedUnderItsIdentifier() {
        StoredComponent submittedHead = storedComponent(headBinding.bundleId()).bundleUri(SUBMITTED_IDENTIFIER).build();
        when(submissions.identifiedVersion(eq("solo-head"), eq(headBinding.bundleId()), anyString(), eq(context)))
                .thenReturn(new SubmissionLookup.Found(headBinding, headBinding.bundleId(), "e30=", submittedHead));
    }

    @Test
    void assertThat_evidenceNamesTheSubmittedComponentAndItsController_passes() {
        givenHeadServedWith(evidence().subject(SUBMITTED_IDENTIFIER).controllerId(headBinding.controllerId()).build());

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_evidenceNamesAnotherComponent_fails() {
        givenHeadServedWith(evidence()
                .subject("http://store/documents/other-head-1a2b")
                .controllerId(headBinding.controllerId())
                .build());

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    @Test
    void assertThat_evidenceNamesAnotherController_fails() {
        givenHeadServedWith(evidence().subject(SUBMITTED_IDENTIFIER).controllerId("other-controller-9f9f").build());

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    private void givenHeadServedWith(NonRepudiationEvidence headEvidence) {
        ServedComponent servedHead = new ServedComponent(headBinding.bundleId(), new byte[0], headEvidence);
        when(nonRepudiation.evidence("solo-head", context)).thenReturn(new EvidenceLookup.Found(headBinding, servedHead));
    }
}
