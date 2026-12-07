package org.commonprovenanceframework.e2e.scenario.load;

import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.io.InputStream;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLocation;

@Component
public class ScenarioParser {

    private final ObjectMapper mapper = YAMLMapper.builder().build();

    public Scenario parse(ScenarioLocation location) {
        try (InputStream descriptor = location.descriptor().getInputStream()) {
            return mapper.readValue(descriptor, Scenario.class);
        } catch (IOException | JacksonException e) {
            throw new ScenarioParseException(location, e);
        }
    }
}
