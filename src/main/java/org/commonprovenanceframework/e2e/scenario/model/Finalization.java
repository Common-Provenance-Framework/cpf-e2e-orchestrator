package org.commonprovenanceframework.e2e.scenario.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record Finalization(
        @NotNull Origin origin,
        @NotBlank String bundleName,
        List<@ComponentId String> precursors,
        @Positive Integer forwardConnectors
) {

    public enum Origin {
        @JsonProperty("chainHead")
        CHAIN_HEAD,
        @JsonProperty("link")
        LINK
    }
}
