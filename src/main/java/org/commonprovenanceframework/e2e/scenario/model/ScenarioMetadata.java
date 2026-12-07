package org.commonprovenanceframework.e2e.scenario.model;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record ScenarioMetadata(
        @NotBlank String name,
        String description,
        Map<String, String> labels
) {
}
