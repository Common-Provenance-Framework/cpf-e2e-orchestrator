package org.commonprovenanceframework.e2e.scenario.validate.rules;

import org.commonprovenanceframework.e2e.scenario.model.Actor;
import org.commonprovenanceframework.e2e.scenario.model.ComponentSpec;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioRule;
import org.commonprovenanceframework.e2e.scenario.validate.ValidationStage;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class SigningIdentityRule implements ScenarioRule {

    @Override
    public ValidationStage stage() {
        return ValidationStage.IDENTITY;
    }

    @Override
    public List<ScenarioViolation> check(Scenario scenario) {
        List<Actor> actors = scenario.actors() == null ? List.of() : scenario.actors();

        List<ScenarioViolation> violations = new ArrayList<>(oneIdentityPerController(actors));
        Map<String, String> controllers = new LinkedHashMap<>();
        actors.forEach(actor -> controllers.putIfAbsent(actor.id(), actor.controller()));

        for (ComponentSpec component : scenario.ingestion().components()) {
            String signedBy = component.signedBy();
            if (signedBy == null) {
                continue;
            }
            String controller = controllers.get(signedBy);
            if (!component.controller().equals(controller)) {
                violations.add(new ScenarioViolation(
                        String.format("ingestion.components[%s].signedBy", component.id()),
                        String.format(
                                "names actor '%s' of controller '%s', not of '%s'",
                                signedBy, controller, component.controller())));
            }
        }
        return violations;
    }

    private List<ScenarioViolation> oneIdentityPerController(List<Actor> actors) {
        Map<String, Integer> identities = new LinkedHashMap<>();
        actors.forEach(actor -> identities.merge(actor.controller(), 1, Integer::sum));
        return identities.entrySet().stream()
                .filter(controller -> controller.getValue() > 1)
                .map(controller -> new ScenarioViolation(
                        "actors",
                        String.format(
                                "declare %d signing identities for controller '%s', which may hold at most one",
                                controller.getValue(), controller.getKey())))
                .toList();
    }
}
