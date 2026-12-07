package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SigningCertificateRegisteredAssertionTest {

    private final NonRepudiationEvidenceReader evidenceReader = mock(NonRepudiationEvidenceReader.class);
    private final SigningCertificateRegisteredAssertion assertion =
            new SigningCertificateRegisteredAssertion(evidenceReader);

    private final ComponentBinding headBinding = binding("solo-head").build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @BeforeEach
    void headIsBoundToARegisteredSignerCertificate() {
        when(evidenceReader.holdsSigner(headBinding.controllerId())).thenReturn(true);
        when(evidenceReader.readBoundCertificateDigest(headBinding.controllerId(), headBinding.bundleId()))
                .thenReturn(Optional.of("bound-certificate-digest"));
    }

    @Test
    void assertThat_boundCertificateIsAmongTheKnownOnes_passes() {
        when(evidenceReader.readKnownCertificateDigests(headBinding.controllerId()))
                .thenReturn(Set.of("bound-certificate-digest"));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_trustedPartyServesNoKnownCertificate_fails() {
        when(evidenceReader.readKnownCertificateDigests(headBinding.controllerId())).thenReturn(Set.of());

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }
}
