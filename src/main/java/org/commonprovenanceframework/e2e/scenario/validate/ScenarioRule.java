package org.commonprovenanceframework.e2e.scenario.validate;

import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;

import java.util.List;

/**
 * One rule that a scenario must follow before the suite accepts it. Each implementation is a Spring
 * component, and {@link ScenarioValidator} collects it. So adding a rule only means adding a class.
 */
public interface ScenarioRule {

    /**
     * @return the stage of this rule. A stage runs only when every earlier stage passed.
     */
    ValidationStage stage();

    /**
     * @param scenario the parsed scenario, which already passes every rule of the earlier stages
     * @return the problems found in the scenario, empty when it follows this rule
     */
    List<ScenarioViolation> check(Scenario scenario);
}
