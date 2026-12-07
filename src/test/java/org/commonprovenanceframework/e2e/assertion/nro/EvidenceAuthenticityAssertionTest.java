package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.commonprovenanceframework.e2e.organization.ControllerPlacements;
import org.commonprovenanceframework.e2e.organization.Organization;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.NonRepudiationEvidenceBuilder.evidence;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EvidenceAuthenticityAssertionTest {

    private static final String TRUST_ANCHOR = "MIIBanchor==";

    private final NonRepudiationLookup nonRepudiation = mock(NonRepudiationLookup.class);
    private final NonRepudiationEvidenceReader evidenceReader = mock(NonRepudiationEvidenceReader.class);
    private final ControllerPlacements placements = new ControllerPlacements();
    private final EvidenceAuthenticityAssertion assertion =
            new EvidenceAuthenticityAssertion(nonRepudiation, evidenceReader, placements);

    private final ComponentBinding headBinding = binding("solo-head").build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @Test
    void assertThat_evidenceVerifiesUnderADeclaredTrustAnchor_passes() {
        NonRepudiationEvidence headEvidence = evidence().signingCertificate(TRUST_ANCHOR).build();
        givenHeadServedWith(headEvidence);
        when(evidenceReader.verifiesOnItsOwn(headEvidence)).thenReturn(true);
        placeHeadControllerInOrganizationTrusting(TRUST_ANCHOR);

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_evidenceDoesNotVerify_fails() {
        NonRepudiationEvidence headEvidence = evidence().signingCertificate(TRUST_ANCHOR).build();
        givenHeadServedWith(headEvidence);
        when(evidenceReader.verifiesOnItsOwn(headEvidence)).thenReturn(false);
        placeHeadControllerInOrganizationTrusting(TRUST_ANCHOR);

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    @Test
    void assertThat_evidenceVerifiesUnderAnUndeclaredCertificate_fails() {
        NonRepudiationEvidence headEvidence = evidence().signingCertificate("MIIBundeclared==").build();
        givenHeadServedWith(headEvidence);
        when(evidenceReader.verifiesOnItsOwn(headEvidence)).thenReturn(true);
        placeHeadControllerInOrganizationTrusting(TRUST_ANCHOR);

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    private void givenHeadServedWith(NonRepudiationEvidence headEvidence) {
        ServedComponent servedHead = new ServedComponent(headBinding.bundleId(), new byte[0], headEvidence);
        when(nonRepudiation.evidence("solo-head", context)).thenReturn(new EvidenceLookup.Found(headBinding, servedHead));
    }

    private void placeHeadControllerInOrganizationTrusting(String trustAnchor) {
        placements.place(headBinding.controllerId(), new Organization("org-a", URI.create("http://store"),
                URI.create("http://trusted-party"), List.of(trustAnchor)));
    }
}
