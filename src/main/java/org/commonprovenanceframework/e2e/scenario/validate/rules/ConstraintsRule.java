package org.commonprovenanceframework.e2e.scenario.validate.rules;

import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioConstraints;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioRule;
import org.commonprovenanceframework.e2e.scenario.validate.ValidationStage;
import org.commonprovenanceframework.e2e.scenario.validate.model.DeclaredIdentifiers;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ConstraintsRule implements ScenarioRule {

    private final ScenarioConstraints constraints;

    @Override
    public ValidationStage stage() {
        return ValidationStage.SHAPE;
    }

    @Override
    public List<ScenarioViolation> check(Scenario scenario) {
        return constraints.validate(scenario, DeclaredIdentifiers.of(scenario), "");
    }
}
