package org.commonprovenanceframework.e2e.scenario.validate.rules;

import org.commonprovenanceframework.e2e.scenario.model.ComponentSpec;
import org.commonprovenanceframework.e2e.scenario.model.Finalization;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioRule;
import org.commonprovenanceframework.e2e.scenario.validate.ValidationStage;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ChainRule implements ScenarioRule {

    @Override
    public ValidationStage stage() {
        return ValidationStage.CHAIN;
    }

    @Override
    public List<ScenarioViolation> check(Scenario scenario) {
        List<ComponentSpec> components = scenario.ingestion().components();
        Map<String, List<String>> successors = successorsOf(components);

        List<ScenarioViolation> violations = new ArrayList<>();
        for (ComponentSpec component : components) {
            violations.addAll(origin(component));
            violations.addAll(precursors(component));
            violations.addAll(connectors(component, successors.get(component.id()).size()));
        }
        return violations.isEmpty() ? cycles(components, successors) : violations;
    }

    private List<ScenarioViolation> origin(ComponentSpec component) {
        boolean linked = !precursorsOf(component).isEmpty();
        Finalization.Origin origin = component.finalization().origin();
        if (origin == Finalization.Origin.CHAIN_HEAD && linked) {
            return List.of(violation(component, "finalization.precursors", "is declared on a chainHead component"));
        }
        if (origin == Finalization.Origin.LINK && !linked) {
            return List.of(violation(component, "finalization.precursors", "is empty on a link component"));
        }
        return List.of();
    }

    private List<ScenarioViolation> precursors(ComponentSpec component) {
        List<String> declared = precursorsOf(component);
        List<ScenarioViolation> violations = new ArrayList<>();
        if (declared.contains(component.id())) {
            violations.add(violation(component, "finalization.precursors", "lists the component itself"));
        }
        declared.stream()
                .filter(precursor -> Collections.frequency(declared, precursor) > 1)
                .distinct()
                .map(precursor -> violation(
                        component,
                        "finalization.precursors",
                        String.format("lists '%s' more than once", precursor)))
                .forEach(violations::add);
        return violations;
    }

    private List<ScenarioViolation> connectors(ComponentSpec component, int successors) {
        Integer declared = component.finalization().forwardConnectors();
        if (declared == null || declared >= successors) {
            return List.of();
        }
        return List.of(violation(
                component,
                "finalization.forwardConnectors",
                String.format("declares %d forward connector(s) for %d successor(s)", declared, successors)));
    }

    private List<ScenarioViolation> cycles(List<ComponentSpec> components, Map<String, List<String>> successors) {
        Map<String, Integer> remaining = new LinkedHashMap<>();
        components.forEach(component -> remaining.put(component.id(), precursorsOf(component).size()));

        Deque<String> ready = new ArrayDeque<>(remaining.entrySet().stream()
                .filter(component -> component.getValue() == 0)
                .map(Map.Entry::getKey)
                .toList());

        int ordered = 0;
        while (!ready.isEmpty()) {
            ordered++;
            for (String successor : successors.get(ready.removeFirst())) {
                if (remaining.merge(successor, -1, Integer::sum) == 0) {
                    ready.add(successor);
                }
            }
        }

        if (ordered == components.size()) {
            return List.of();
        }
        List<String> cyclic = remaining.entrySet().stream()
                .filter(component -> component.getValue() > 0)
                .map(Map.Entry::getKey)
                .toList();
        return List.of(new ScenarioViolation(
                "ingestion.components", String.format("form a cycle through %s", cyclic)));
    }

    private Map<String, List<String>> successorsOf(List<ComponentSpec> components) {
        Map<String, List<String>> successors = new LinkedHashMap<>();
        components.forEach(component -> successors.put(component.id(), new ArrayList<>()));
        for (ComponentSpec component : components) {
            precursorsOf(component).stream()
                    .filter(successors::containsKey)
                    .forEach(precursor -> successors.get(precursor).add(component.id()));
        }
        return successors;
    }

    private List<String> precursorsOf(ComponentSpec component) {
        List<String> declared = component.finalization().precursors();
        return declared == null ? List.of() : declared;
    }

    private ScenarioViolation violation(ComponentSpec component, String property, String message) {
        return new ScenarioViolation(
                String.format("ingestion.components[%s].%s", component.id(), property), message);
    }
}
