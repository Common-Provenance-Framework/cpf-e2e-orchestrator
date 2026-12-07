package org.commonprovenanceframework.e2e.scenario.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record Ingestion(
        @NotNull Mode mode,
        @NotEmpty List<@Valid ComponentSpec> components
) {

    public enum Mode {
        @JsonProperty("generator")
        GENERATOR
    }
}
