package org.commonprovenanceframework.e2e.assertion.validate;

import org.commonprovenanceframework.e2e.assertion.DeclaredChain;
import org.commonprovenanceframework.e2e.profile.AssertionProfile;
import org.commonprovenanceframework.e2e.profile.AssertionProfileRegistry;
import org.commonprovenanceframework.e2e.scenario.chain.ProvenanceChainGraph;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioRule;
import org.commonprovenanceframework.e2e.scenario.validate.ValidationStage;
import org.commonprovenanceframework.e2e.scenario.validate.model.DeclaredIdentifiers;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

@Component
@RequiredArgsConstructor
public class ProfileExpansionRule implements ScenarioRule {

    private final AssertionProfileRegistry profiles;
    private final ExpectationBinder binder;

    @Override
    public ValidationStage stage() {
        return ValidationStage.EXPECTATIONS;
    }

    @Override
    public List<ScenarioViolation> check(Scenario scenario) {
        List<String> names = scenario.assertionProfiles() == null ? List.of() : scenario.assertionProfiles();
        if (names.isEmpty()) {
            return List.of();
        }

        DeclaredIdentifiers declared = DeclaredIdentifiers.of(scenario);
        DeclaredChain chain = chainOf(scenario);

        List<ScenarioViolation> violations = new ArrayList<>();
        for (String name : names) {
            Optional<AssertionProfile> profile = profiles.find(name);
            if (profile.isEmpty()) {
                violations.add(new ScenarioViolation("assertionProfiles", String.format(
                        "name '%s', which is not registered; registered profiles are %s",
                        name, new TreeSet<>(profiles.keys()))));
                continue;
            }
            for (ExpectationSpec expectation : profile.get().expectationsFor(chain)) {
                violations.addAll(binder.check(
                        String.format("%s[%s]", name, expectation.name()), expectation, declared));
            }
        }
        return violations;
    }

    private DeclaredChain chainOf(Scenario scenario) {
        return new DeclaredChain(
                ProvenanceChainGraph.of(scenario.ingestion().components()));
    }
}
