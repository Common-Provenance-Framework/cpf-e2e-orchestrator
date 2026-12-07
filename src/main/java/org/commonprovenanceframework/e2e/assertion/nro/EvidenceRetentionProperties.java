package org.commonprovenanceframework.e2e.assertion.nro;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "e2e.evidence")
public record EvidenceRetentionProperties(
        @NotNull @DefaultValue("PT5S") Duration retentionWindow
) {
}
