package org.commonprovenanceframework.e2e.scenario.model;

import org.commonprovenanceframework.e2e.scenario.validate.constraint.ControllerId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

public record Actor(
        @NotBlank String id,
        @NotBlank @ControllerId String controller,
        @Valid ActorCredentials credentials
) {
}
