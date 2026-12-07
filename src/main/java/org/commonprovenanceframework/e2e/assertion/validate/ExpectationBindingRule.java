package org.commonprovenanceframework.e2e.assertion.validate;

import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioRule;
import org.commonprovenanceframework.e2e.scenario.validate.ValidationStage;
import org.commonprovenanceframework.e2e.scenario.validate.model.DeclaredIdentifiers;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ExpectationBindingRule implements ScenarioRule {

    private final ExpectationBinder binder;

    @Override
    public ValidationStage stage() {
        return ValidationStage.EXPECTATIONS;
    }

    @Override
    public List<ScenarioViolation> check(Scenario scenario) {
        List<ExpectationSpec> expectations =
                scenario.expectations() == null ? List.of() : scenario.expectations();
        DeclaredIdentifiers declared = DeclaredIdentifiers.of(scenario);

        return expectations.stream()
                .flatMap(expectation -> binder
                        .check(String.format("expectations[%s]", expectation.name()), expectation, declared)
                        .stream())
                .toList();
    }
}
