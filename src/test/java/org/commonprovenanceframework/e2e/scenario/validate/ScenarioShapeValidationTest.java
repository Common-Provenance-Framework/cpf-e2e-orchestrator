package org.commonprovenanceframework.e2e.scenario.validate;

import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ScenarioShapeValidationTest {

    private final ScenarioValidator validator = ScenarioFixtures.structuralValidator();

    @Test
    void validate_componentOfAnUndeclaredController_isRejected() {
        Scenario scenario = ScenarioFixtures.fixture("unknown-controller");

        List<ScenarioViolation> violations = validator.validate(scenario).violations();

        assertThat(violations).singleElement().extracting(ScenarioViolation::path)
                .isEqualTo("ingestion.components[0].controller");
    }
}
