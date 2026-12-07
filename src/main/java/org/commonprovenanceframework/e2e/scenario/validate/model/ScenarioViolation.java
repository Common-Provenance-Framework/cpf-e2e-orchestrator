package org.commonprovenanceframework.e2e.scenario.validate.model;

public record ScenarioViolation(String path, String message) {

    public String describe() {
        return path.isBlank() ? message : String.format("%s %s", path, message);
    }
}
