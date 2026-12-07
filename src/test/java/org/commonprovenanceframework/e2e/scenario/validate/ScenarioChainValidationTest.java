package org.commonprovenanceframework.e2e.scenario.validate;

import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ScenarioChainValidationTest {

    private final ScenarioValidator validator = ScenarioFixtures.structuralValidator();

    @Test
    void validate_cyclicChain_isRejected() {
        Scenario scenario = ScenarioFixtures.fixture("cyclic-chain");

        List<ScenarioViolation> violations = validator.validate(scenario).violations();

        assertThat(violations).singleElement().extracting(ScenarioViolation::path)
                .isEqualTo("ingestion.components");
    }
}
