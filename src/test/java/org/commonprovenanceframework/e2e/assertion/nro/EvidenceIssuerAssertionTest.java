package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.commonprovenanceframework.e2e.nro.model.TrustedPartyIdentity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.NonRepudiationEvidenceBuilder.evidence;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EvidenceIssuerAssertionTest {

    private final NonRepudiationLookup nonRepudiation = mock(NonRepudiationLookup.class);
    private final NonRepudiationEvidenceReader evidenceReader = mock(NonRepudiationEvidenceReader.class);
    private final EvidenceIssuerAssertion assertion = new EvidenceIssuerAssertion(nonRepudiation, evidenceReader);

    private final ComponentBinding headBinding = binding("solo-head").build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @BeforeEach
    void headServedWithEvidenceIssuedByTheTrustedParty() {
        ServedComponent servedHead = new ServedComponent(headBinding.bundleId(), new byte[0],
                evidence().issuer("trusted-party-1").build());
        when(nonRepudiation.evidence("solo-head", context)).thenReturn(new EvidenceLookup.Found(headBinding, servedHead));
    }

    @Test
    void assertThat_issuerMatchesTheServedIdentity_passes() {
        when(evidenceReader.readTrustedPartyIdentity(headBinding.controllerId()))
                .thenReturn(Optional.of(new TrustedPartyIdentity("trusted-party-1")));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_trustedPartyServesNoIdentity_fails() {
        when(evidenceReader.readTrustedPartyIdentity(headBinding.controllerId())).thenReturn(Optional.empty());

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }
}
