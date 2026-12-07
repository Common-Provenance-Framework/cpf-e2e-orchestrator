package org.commonprovenanceframework.e2e.scenario.model;

import org.commonprovenanceframework.e2e.scenario.validate.constraint.ActorId;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ControllerId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ComponentSpec(
        @NotBlank String id,
        @NotBlank @ControllerId String controller,
        @ActorId String signedBy,
        @NotNull @Valid Finalization finalization,
        List<@Valid DescribedObject> describedObjects
) {
}
