package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.NonRepudiationEvidenceBuilder.evidence;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VersionEvidenceAssertionTest {

    private static final String FIRST_VERSION_ID = "solo-head-1a2b";
    private static final String SECOND_VERSION_ID = "solo-head-1a2b-v2";

    private final NonRepudiationEvidenceReader evidenceReader = mock(NonRepudiationEvidenceReader.class);
    private final VersionEvidenceAssertion assertion = new VersionEvidenceAssertion(evidenceReader);

    private final ComponentBinding headBinding = binding("solo-head")
            .versionIds(FIRST_VERSION_ID, SECOND_VERSION_ID)
            .build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @Test
    void assertThat_everyVersionServedWithVerifiedEvidenceAttestingItsDigest_passes() {
        NonRepudiationEvidence firstEvidence = givenVersionServed(FIRST_VERSION_ID, "first-digest", "first-digest");
        NonRepudiationEvidence secondEvidence = givenVersionServed(SECOND_VERSION_ID, "second-digest", "second-digest");
        when(evidenceReader.verifiesOnItsOwn(firstEvidence)).thenReturn(true);
        when(evidenceReader.verifiesOnItsOwn(secondEvidence)).thenReturn(true);

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_secondVersionDigestsToWhatItsEvidenceDoesNotAttest_fails() {
        NonRepudiationEvidence firstEvidence = givenVersionServed(FIRST_VERSION_ID, "first-digest", "first-digest");
        NonRepudiationEvidence secondEvidence = givenVersionServed(SECOND_VERSION_ID, "second-digest", "changed-digest");
        when(evidenceReader.verifiesOnItsOwn(firstEvidence)).thenReturn(true);
        when(evidenceReader.verifiesOnItsOwn(secondEvidence)).thenReturn(true);

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    @Test
    void assertThat_secondVersionEvidenceDoesNotVerify_fails() {
        NonRepudiationEvidence firstEvidence = givenVersionServed(FIRST_VERSION_ID, "first-digest", "first-digest");
        NonRepudiationEvidence secondEvidence = givenVersionServed(SECOND_VERSION_ID, "second-digest", "second-digest");
        when(evidenceReader.verifiesOnItsOwn(firstEvidence)).thenReturn(true);
        when(evidenceReader.verifiesOnItsOwn(secondEvidence)).thenReturn(false);

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    private NonRepudiationEvidence givenVersionServed(String versionId, String attestedDigest,
                                                      String recomputedDigest) {
        NonRepudiationEvidence versionEvidence = evidence()
                .token(String.format("%s-token", versionId))
                .subject(versionId)
                .componentDigest(attestedDigest)
                .build();
        byte[] servedBytes = versionId.getBytes(StandardCharsets.UTF_8);
        when(evidenceReader.readComponent(headBinding.controllerId(), versionId))
                .thenReturn(Optional.of(new ServedComponent(versionId, servedBytes, versionEvidence)));
        when(evidenceReader.digestOf(servedBytes, "SHA-256")).thenReturn(Optional.of(recomputedDigest));
        return versionEvidence;
    }
}
