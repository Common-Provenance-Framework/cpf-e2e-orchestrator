package org.commonprovenanceframework.e2e.scenario.model;

import jakarta.validation.constraints.NotBlank;

public record ProvenanceController(
        @NotBlank String id,
        String organization
) {
}
