package org.commonprovenanceframework.e2e.scenario.validate;

import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ScenarioIdentityValidationTest {

    private final ScenarioValidator validator = ScenarioFixtures.structuralValidator();

    @Test
    void validate_twoComponentsUnderOneIdentifier_isRejected() {
        Scenario scenario = ScenarioFixtures.fixture("duplicate-component-id");

        List<ScenarioViolation> violations = validator.validate(scenario).violations();

        assertThat(violations).singleElement().extracting(ScenarioViolation::path)
                .isEqualTo("ingestion.components");
    }

    @Test
    void validate_controllerWithTwoSigningIdentities_isRejected() {
        Scenario scenario = ScenarioFixtures.fixture("two-signing-identities");

        List<ScenarioViolation> violations = validator.validate(scenario).violations();

        assertThat(violations).singleElement().extracting(ScenarioViolation::path)
                .isEqualTo("actors");
    }

    @Test
    void validate_moreControllersThanRegisteredOrganizations_isRejected() {
        Scenario scenario = ScenarioFixtures.fixture("too-many-controllers");

        List<ScenarioViolation> violations = validator.validate(scenario).violations();

        assertThat(violations).singleElement().extracting(ScenarioViolation::path)
                .isEqualTo("provenanceControllers");
    }
}
