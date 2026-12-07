package org.commonprovenanceframework.e2e.scenario.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record Scenario(
        @NotNull @Valid ScenarioMetadata metadata,
        @NotEmpty List<@Valid ProvenanceController> provenanceControllers,
        List<@Valid Actor> actors,
        @NotNull @Valid Ingestion ingestion,
        List<String> assertionProfiles,
        List<@Valid ExpectationSpec> expectations
) {
}
