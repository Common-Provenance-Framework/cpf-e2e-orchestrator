package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.commonprovenanceframework.e2e.nro.model.CertificateValidity;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.NonRepudiationEvidenceBuilder.evidence;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EvidenceCertificateValidAtIssueAssertionTest {

    private static final String SIGNING_CERTIFICATE = "MIIBsigning==";

    private final NonRepudiationLookup nonRepudiation = mock(NonRepudiationLookup.class);
    private final NonRepudiationEvidenceReader evidenceReader = mock(NonRepudiationEvidenceReader.class);
    private final EvidenceCertificateValidAtIssueAssertion assertion =
            new EvidenceCertificateValidAtIssueAssertion(nonRepudiation, evidenceReader);

    private final ComponentBinding headBinding = binding("solo-head").build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @BeforeEach
    void signingCertificateIsValidThroughout2026() {
        when(evidenceReader.validityOf(SIGNING_CERTIFICATE)).thenReturn(Optional.of(new CertificateValidity(
                Instant.parse("2026-01-01T00:00:00Z"), Instant.parse("2027-01-01T00:00:00Z"))));
    }

    @Test
    void assertThat_evidenceIssuedWithinTheCertificateValidity_passes() {
        givenHeadEvidenceIssuedAt(Instant.parse("2026-06-01T00:00:00Z"));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_evidenceIssuedAfterTheCertificateExpired_fails() {
        givenHeadEvidenceIssuedAt(Instant.parse("2027-03-01T00:00:00Z"));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    private void givenHeadEvidenceIssuedAt(Instant issuedAt) {
        ServedComponent servedHead = new ServedComponent(headBinding.bundleId(), new byte[0],
                evidence().signingCertificate(SIGNING_CERTIFICATE).issuedAt(issuedAt).build());
        when(nonRepudiation.evidence("solo-head", context)).thenReturn(new EvidenceLookup.Found(headBinding, servedHead));
    }
}
