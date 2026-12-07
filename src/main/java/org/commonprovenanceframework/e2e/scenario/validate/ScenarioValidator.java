package org.commonprovenanceframework.e2e.scenario.validate;

import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import org.commonprovenanceframework.e2e.scenario.validate.model.ValidationResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class ScenarioValidator {

    private final Map<ValidationStage, List<ScenarioRule>> rules;

    public ScenarioValidator(List<ScenarioRule> rules) {
        this.rules = rules.stream().collect(Collectors.groupingBy(ScenarioRule::stage));
    }

    public ValidationResult validate(Scenario scenario) {
        for (ValidationStage stage : ValidationStage.values()) {
            List<ScenarioViolation> violations = rules.getOrDefault(stage, List.of()).stream()
                    .flatMap(rule -> rule.check(scenario).stream())
                    .toList();
            if (!violations.isEmpty()) {
                return new ValidationResult(violations);
            }
        }
        return ValidationResult.valid();
    }
}
