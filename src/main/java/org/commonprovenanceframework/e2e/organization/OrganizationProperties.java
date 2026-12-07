package org.commonprovenanceframework.e2e.organization;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

// Bound to "e2e" because a list cannot sit at a prefix of its own.
@Validated
@ConfigurationProperties(prefix = "e2e")
public record OrganizationProperties(
        @NotEmpty List<@Valid Organization> organizations
) {
}
