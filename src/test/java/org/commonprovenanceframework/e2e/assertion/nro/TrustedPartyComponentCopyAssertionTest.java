package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.NonRepudiationEvidenceBuilder.evidence;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TrustedPartyComponentCopyAssertionTest {

    private static final byte[] RETAINED_COPY = "retained copy".getBytes(StandardCharsets.UTF_8);

    private final NonRepudiationLookup nonRepudiation = mock(NonRepudiationLookup.class);
    private final NonRepudiationEvidenceReader evidenceReader = mock(NonRepudiationEvidenceReader.class);
    private final TrustedPartyComponentCopyAssertion assertion =
            new TrustedPartyComponentCopyAssertion(nonRepudiation, evidenceReader);

    private final ComponentBinding headBinding = binding("solo-head").build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @BeforeEach
    void headServedWithEvidenceAttestingItsDigest() {
        ServedComponent servedHead = new ServedComponent(headBinding.bundleId(), new byte[0],
                evidence().componentDigest("attested-digest").build());
        when(nonRepudiation.evidence("solo-head", context)).thenReturn(new EvidenceLookup.Found(headBinding, servedHead));
    }

    @Test
    void assertThat_retainedCopyDigestsToTheAttestedDigest_passes() {
        when(evidenceReader.readRetainedComponent(headBinding.controllerId(), headBinding.bundleId()))
                .thenReturn(Optional.of(RETAINED_COPY));
        when(evidenceReader.digestOf(RETAINED_COPY, "SHA-256")).thenReturn(Optional.of("attested-digest"));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_trustedPartyRetainsNoCopy_fails() {
        when(evidenceReader.readRetainedComponent(headBinding.controllerId(), headBinding.bundleId()))
                .thenReturn(Optional.empty());

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    @Test
    void assertThat_retainedCopyDigestsToAnotherDigest_fails() {
        when(evidenceReader.readRetainedComponent(headBinding.controllerId(), headBinding.bundleId()))
                .thenReturn(Optional.of(RETAINED_COPY));
        when(evidenceReader.digestOf(RETAINED_COPY, "SHA-256")).thenReturn(Optional.of("another-digest"));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }
}
