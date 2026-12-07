package org.commonprovenanceframework.e2e.assertion.nro.model;

import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import jakarta.validation.constraints.NotBlank;

/**
 * @param component the scenario component whose non-repudiation evidence is checked
 */
public record ComponentArguments(@NotBlank @ComponentId String component) {
}
