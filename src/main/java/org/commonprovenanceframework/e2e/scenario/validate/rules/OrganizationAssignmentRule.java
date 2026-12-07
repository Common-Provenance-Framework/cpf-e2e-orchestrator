package org.commonprovenanceframework.e2e.scenario.validate.rules;

import org.commonprovenanceframework.e2e.organization.OrganizationRegistry;
import org.commonprovenanceframework.e2e.scenario.model.ProvenanceController;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioRule;
import org.commonprovenanceframework.e2e.scenario.validate.ValidationStage;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class OrganizationAssignmentRule implements ScenarioRule {

    private final OrganizationRegistry organizations;

    @Override
    public ValidationStage stage() {
        return ValidationStage.IDENTITY;
    }

    @Override
    public List<ScenarioViolation> check(Scenario scenario) {
        List<ProvenanceController> controllers = scenario.provenanceControllers();
        long named = controllers.stream().filter(controller -> controller.organization() != null).count();

        if (named == 0) {
            return controllers.size() <= organizations.size() ? List.of() : List.of(violation(String.format(
                    "declares %d controllers but only %d organizations are registered",
                    controllers.size(), organizations.size())));
        }
        if (named < controllers.size()) {
            return List.of(violation(String.format("""
                    declares an organization for %d of %d controllers, \
                    but it must be declared for all of them or for none""", named, controllers.size())));
        }
        long distinct = controllers.stream().map(ProvenanceController::organization).distinct().count();
        return distinct <= organizations.size() ? List.of() : List.of(violation(String.format(
                "declares %d organizations but only %d are registered", distinct, organizations.size())));
    }

    private ScenarioViolation violation(String message) {
        return new ScenarioViolation("provenanceControllers", message);
    }
}
