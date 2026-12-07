package org.commonprovenanceframework.e2e.assertion.validate;

import org.commonprovenanceframework.e2e.assertion.BoundExpectationFactory;
import org.commonprovenanceframework.e2e.assertion.SubmittedComponentLookup;
import org.commonprovenanceframework.e2e.assertion.chain.ComponentAvailableAssertion;
import org.commonprovenanceframework.e2e.profile.strict.StrictChainProfile;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioValidator;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ExpectationValidationTest {

    private final ScenarioValidator validator = ScenarioFixtures.validator(
            ScenarioFixtures.assertionRegistry(new ComponentAvailableAssertion(mock(SubmittedComponentLookup.class),
                    mock(ProvenanceStoreReader.class))),
            ScenarioFixtures.profileRegistry(new StrictChainProfile(new BoundExpectationFactory(new ObjectMapper()))));

    @Test
    void validate_expectationThatFitsItsAssertion_isAccepted() {
        Scenario scenario = ScenarioFixtures.fixture("valid-expectation");

        List<ScenarioViolation> violations = validator.validate(scenario).violations();

        assertThat(violations).isEmpty();
    }

    @Test
    void validate_expectationOfAnUnregisteredType_isRejected() {
        Scenario scenario = ScenarioFixtures.fixture("unknown-assertion-type");

        List<ScenarioViolation> violations = validator.validate(scenario).violations();

        assertThat(violations).singleElement().extracting(ScenarioViolation::path)
                .isEqualTo("expectations[available].type");
    }

    @Test
    void validate_unregisteredAssertionProfile_isRejected() {
        Scenario scenario = ScenarioFixtures.fixture("unknown-assertion-profile");

        List<ScenarioViolation> violations = validator.validate(scenario).violations();

        assertThat(violations).singleElement().extracting(ScenarioViolation::path)
                .isEqualTo("assertionProfiles");
    }
}
