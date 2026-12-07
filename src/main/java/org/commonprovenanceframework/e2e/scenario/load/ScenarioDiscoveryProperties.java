package org.commonprovenanceframework.e2e.scenario.load;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "e2e.scenarios")
public record ScenarioDiscoveryProperties(
        @DefaultValue("classpath*:scenarios/") String root,
        @DefaultValue("scenario.yaml") String descriptorName
) {

    public String descriptorPattern() {
        String normalised = root.endsWith("/") ? root : String.format("%s/", root);
        return String.format("%s*/%s", normalised, descriptorName);
    }
}