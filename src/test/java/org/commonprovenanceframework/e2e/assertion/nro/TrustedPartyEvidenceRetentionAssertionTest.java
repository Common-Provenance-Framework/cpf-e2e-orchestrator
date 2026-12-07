package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.Pause;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.NonRepudiationEvidenceBuilder.evidence;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TrustedPartyEvidenceRetentionAssertionTest {

    private final NonRepudiationLookup nonRepudiation = mock(NonRepudiationLookup.class);
    private final NonRepudiationEvidenceReader evidenceReader = mock(NonRepudiationEvidenceReader.class);
    private final TrustedPartyEvidenceRetentionAssertion assertion = new TrustedPartyEvidenceRetentionAssertion(
            nonRepudiation, evidenceReader, new EvidenceRetentionProperties(Duration.ofSeconds(5)), mock(Pause.class));

    private final ComponentBinding headBinding = binding("solo-head").build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    private final NonRepudiationEvidence componentEvidence = evidenceFor("component");
    private final NonRepudiationEvidence traversalInformationEvidence = evidenceFor("traversal-information");
    private final NonRepudiationEvidence domainSpecificEvidence = evidenceFor("domain-specific-part");

    @BeforeEach
    void headAndBothViewsServedWithEvidence() {
        when(nonRepudiation.evidence("solo-head", context)).thenReturn(foundWith(componentEvidence));
        when(nonRepudiation.traversalInformation("solo-head", context))
                .thenReturn(foundWith(traversalInformationEvidence));
        when(nonRepudiation.domainSpecific("solo-head", context)).thenReturn(foundWith(domainSpecificEvidence));
    }

    @Test
    void assertThat_trustedPartyRetainsEveryPiece_passes() {
        when(evidenceReader.readRetainedEvidence(headBinding.controllerId(), headBinding.bundleId()))
                .thenReturn(List.of(componentEvidence, traversalInformationEvidence, domainSpecificEvidence));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_trustedPartyNeverRetainsTheDomainSpecificEvidence_fails() {
        when(evidenceReader.readRetainedEvidence(headBinding.controllerId(), headBinding.bundleId()))
                .thenReturn(List.of(componentEvidence, traversalInformationEvidence));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    @Test
    void assertThat_missingPieceAppearsOnALaterRead_passes() {
        when(evidenceReader.readRetainedEvidence(headBinding.controllerId(), headBinding.bundleId())).thenReturn(
                List.of(componentEvidence, traversalInformationEvidence),
                List.of(componentEvidence, traversalInformationEvidence, domainSpecificEvidence));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    private NonRepudiationEvidence evidenceFor(String part) {
        return evidence()
                .token(String.format("%s-token", part))
                .componentDigest(String.format("%s-digest", part))
                .subject(headBinding.bundleId())
                .build();
    }

    private EvidenceLookup.Found foundWith(NonRepudiationEvidence servedEvidence) {
        return new EvidenceLookup.Found(headBinding,
                new ServedComponent(headBinding.bundleId(), new byte[0], servedEvidence));
    }
}
