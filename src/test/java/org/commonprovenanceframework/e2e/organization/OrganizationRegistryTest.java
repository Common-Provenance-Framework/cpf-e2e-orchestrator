package org.commonprovenanceframework.e2e.organization;

import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OrganizationRegistryTest {

    @Test
    void assign_controllersNamingNoOrganization_getOneEachInDeclarationOrder() {
        OrganizationRegistry registry = ScenarioFixtures.organizationRegistry();

        Map<String, Organization> assignment = registry.assign(ScenarioFixtures.testScenario("three-party-chain"));

        assertThat(assignment.keySet())
                .containsExactly("hospital-org", "pathology-lab-org", "ai-research-org");
        assertThat(assignment.values())
                .extracting(Organization::id)
                .containsExactly("org-a", "org-b", "org-c");
    }

    @Test
    void assign_controllersNamingOrganizations_shareOnePerLabelInOrderOfFirstUse() {
        OrganizationRegistry registry = ScenarioFixtures.organizationRegistry();
        Scenario hospitalAndPathologyLabShareOneLabelAndAiResearchHasAnother =
                ScenarioFixtures.fixture("shared-organization");

        Map<String, Organization> assignment =
                registry.assign(hospitalAndPathologyLabShareOneLabelAndAiResearchHasAnother);

        assertThat(assignment.keySet())
                .containsExactly("hospital-org", "pathology-lab-org", "ai-research-org");
        assertThat(assignment.values())
                .extracting(Organization::id)
                .containsExactly("org-a", "org-a", "org-b");
    }
}
