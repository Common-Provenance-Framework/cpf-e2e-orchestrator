package org.commonprovenanceframework.e2e.ingestion;

import org.commonprovenanceframework.e2e.ingestion.client.OrgSimClient;
import org.commonprovenanceframework.e2e.ingestion.client.OrgSimOperationException;
import org.commonprovenanceframework.e2e.ingestion.client.dto.RegisterControllerRequest;
import org.commonprovenanceframework.e2e.ingestion.model.RunScope;
import org.commonprovenanceframework.e2e.organization.ControllerPlacements;
import org.commonprovenanceframework.e2e.organization.Organization;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.scenario.model.ProvenanceController;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ControllerRegistrarTest {

    private static final Organization ORG_A = new Organization("org-a", URI.create("http://store-a:8080"),
            URI.create("http://tp-a:8020"), List.of());
    private static final RunScope SCOPE = new RunScope("0a1b2c3d");

    private final OrgSimClient orgSim = mock(OrgSimClient.class);
    private final ControllerPlacements placements = new ControllerPlacements();
    private final ControllerRegistrar registrar = new ControllerRegistrar(orgSim, placements);

    @Test
    void register_issuedIdentity_registersAtTheOrganizationStoreAndPlacesTheController() {
        ParsedScenario singleHead = parsedFrom("single-head", "solo-org");
        ProvenanceController soloOrg = singleHead.scenario().provenanceControllers().getFirst();

        registrar.register(soloOrg, singleHead, SCOPE);

        verify(orgSim).register(
                new RegisterControllerRequest("solo-org-0a1b2c3d", "http://store-a:8080", null, null, null));
        assertThat(placements.organizationOf("solo-org-0a1b2c3d")).isEqualTo(ORG_A);
    }

    @Test
    void register_suppliedIdentity_sendsTheCertificateKeyAndChain() {
        ParsedScenario suppliedCredentials = parsedFrom("supplied-credentials", "suppliedorg");
        ProvenanceController suppliedOrg = suppliedCredentials.scenario().provenanceControllers().getFirst();

        registrar.register(suppliedOrg, suppliedCredentials, SCOPE);

        verify(orgSim).register(new RegisterControllerRequest("suppliedorg-0a1b2c3d", "http://store-a:8080",
                List.of("INTERMEDIATE-CERTIFICATE"), "CLIENT-CERTIFICATE", "CLIENT-KEY"));
    }

    @Test
    void register_orgSimRefuses_propagatesAndPlacesNothing() {
        ParsedScenario singleHead = parsedFrom("single-head", "solo-org");
        ProvenanceController soloOrg = singleHead.scenario().provenanceControllers().getFirst();
        OrgSimOperationException refusal = new OrgSimOperationException(400, "org-sim answered 400", List.of());
        doThrow(refusal).when(orgSim).register(any());

        assertThatThrownBy(() -> registrar.register(soloOrg, singleHead, SCOPE)).isSameAs(refusal);

        assertThatThrownBy(() -> placements.organizationOf("solo-org-0a1b2c3d"))
                .isInstanceOf(IllegalStateException.class);
    }

    private static ParsedScenario parsedFrom(String testScenario, String controller) {
        return ScenarioFixtures.parsedTestScenario(testScenario, Map.of(controller, ORG_A));
    }
}
