package org.commonprovenanceframework.e2e.nro;

import org.commonprovenanceframework.e2e.nro.client.TrustedPartyClient;
import org.commonprovenanceframework.e2e.nro.client.dto.EvidenceTokenResponse;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.TrustedPartyIdentity;
import org.commonprovenanceframework.e2e.organization.ControllerPlacements;
import org.commonprovenanceframework.e2e.organization.Organization;
import org.commonprovenanceframework.e2e.store.StoreDocuments;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.NonRepudiationEvidenceBuilder.evidence;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwsNonRepudiationEvidenceReaderTest {

    private static final URI TRUSTED_PARTY_A = URI.create("http://trusted-party-a");

    private final TrustedPartyClient trustedParty = mock(TrustedPartyClient.class);
    private final EvidenceTokens tokens = mock(EvidenceTokens.class);
    private final ControllerPlacements placements = new ControllerPlacements();
    private final JwsNonRepudiationEvidenceReader reader =
            new JwsNonRepudiationEvidenceReader(mock(StoreDocuments.class), trustedParty, placements, tokens);

    @BeforeEach
    void controllerIsPlacedInOrganizationA() {
        placements.place("controller-1a2b",
                new Organization("org-a", URI.create("http://store-a"), TRUSTED_PARTY_A, List.of()));
    }

    @Test
    void readRetainedEvidence_upperCaseFormatHoldsNothing_readsTheLowerCaseFormat() {
        NonRepudiationEvidence retained = evidence().token("retained-token").build();
        when(trustedParty.getRetainedTokens(TRUSTED_PARTY_A, "controller-1a2b", "solo-head-1a2b", "JSON"))
                .thenReturn(List.of());
        when(trustedParty.getRetainedTokens(TRUSTED_PARTY_A, "controller-1a2b", "solo-head-1a2b", "json"))
                .thenReturn(List.of(new EvidenceTokenResponse("retained-token")));
        when(tokens.evidenceOf("http://store/ns/solo-head-1a2b", "retained-token")).thenReturn(retained);

        List<NonRepudiationEvidence> evidence =
                reader.readRetainedEvidence("controller-1a2b", "http://store/ns/solo-head-1a2b");

        assertThat(evidence).containsExactly(retained);
    }

    @Test
    void readTrustedPartyIdentity_trustedPartyGivesNoAnswer_returnsEmpty() {
        when(trustedParty.getInfo(TRUSTED_PARTY_A)).thenThrow(new IllegalStateException("connection refused"));

        Optional<TrustedPartyIdentity> identity = reader.readTrustedPartyIdentity("controller-1a2b");

        assertThat(identity).isEmpty();
    }
}
