package org.commonprovenanceframework.e2e.scenario.model;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record ExpectationSpec(
        @NotBlank String type,
        @NotBlank String name,
        String description,
        Map<String, Object> arguments
) {
}
