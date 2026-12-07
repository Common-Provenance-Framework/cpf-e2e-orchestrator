package org.commonprovenanceframework.e2e.scenario.validate.model;

import java.util.List;
import java.util.stream.Collectors;

public record ValidationResult(List<ScenarioViolation> violations) {

    public static ValidationResult valid() {
        return new ValidationResult(List.of());
    }

    public boolean ok() {
        return violations.isEmpty();
    }

    public String describe() {
        return violations.stream().map(ScenarioViolation::describe).collect(Collectors.joining("; "));
    }
}
