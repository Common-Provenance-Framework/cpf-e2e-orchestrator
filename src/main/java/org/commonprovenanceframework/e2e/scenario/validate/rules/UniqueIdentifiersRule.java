package org.commonprovenanceframework.e2e.scenario.validate.rules;

import org.commonprovenanceframework.e2e.scenario.model.Actor;
import org.commonprovenanceframework.e2e.scenario.model.ComponentSpec;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;
import org.commonprovenanceframework.e2e.scenario.model.ProvenanceController;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioRule;
import org.commonprovenanceframework.e2e.scenario.validate.ValidationStage;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

@Component
public class UniqueIdentifiersRule implements ScenarioRule {

    @Override
    public ValidationStage stage() {
        return ValidationStage.IDENTITY;
    }

    @Override
    public List<ScenarioViolation> check(Scenario scenario) {
        List<ComponentSpec> components = scenario.ingestion().components();

        List<ScenarioViolation> violations = new ArrayList<>();
        violations.addAll(duplicates(
                "provenanceControllers", scenario.provenanceControllers(), ProvenanceController::id));
        violations.addAll(duplicates("actors", scenario.actors(), Actor::id));
        violations.addAll(duplicates("ingestion.components", components, ComponentSpec::id));
        violations.addAll(duplicates(
                "ingestion.components.finalization.bundleName",
                components,
                component -> component.finalization().bundleName()));
        violations.addAll(duplicates("expectations", scenario.expectations(), ExpectationSpec::name));
        return violations;
    }

    private <T> List<ScenarioViolation> duplicates(String path, List<T> declared, Function<T, String> id) {
        if (declared == null) {
            return List.of();
        }
        List<String> values = declared.stream().map(id).toList();
        return values.stream()
                .filter(value -> Collections.frequency(values, value) > 1)
                .distinct()
                .map(value -> new ScenarioViolation(path, String.format("declares '%s' more than once", value)))
                .toList();
    }
}
