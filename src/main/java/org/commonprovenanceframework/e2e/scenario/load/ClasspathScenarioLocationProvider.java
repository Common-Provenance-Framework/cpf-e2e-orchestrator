package org.commonprovenanceframework.e2e.scenario.load;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLocation;

@Component
@RequiredArgsConstructor
public class ClasspathScenarioLocationProvider implements ScenarioLocationProvider {

    private final ScenarioDiscoveryProperties properties;
    private final ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    /**
     * Finds every scenario folder. Each folder holds one scenario file, and the folder name is the scenario
     * id.
     */
    @Override
    public List<ScenarioLocation> locations() {
        return Arrays.stream(descriptors())
                .map(this::locationOf)
                .sorted(Comparator.comparing(ScenarioLocation::id))
                .toList();
    }

    private Resource[] descriptors() {
        try {
            return resolver.getResources(properties.descriptorPattern());
        } catch (IOException e) {
            throw new UncheckedIOException(String.format("Cannot resolve %s", properties.descriptorPattern()), e);
        }
    }

    private ScenarioLocation locationOf(Resource descriptor) {
        String scenarioDirectory = parentOf(uriOf(descriptor));
        return new ScenarioLocation(lastSegmentOf(scenarioDirectory), scenarioDirectory, descriptor);
    }

    private String uriOf(Resource descriptor) {
        try {
            return descriptor.getURI().toString();
        } catch (IOException e) {
            throw new UncheckedIOException(String.format("Cannot locate %s", descriptor.getDescription()), e);
        }
    }

    private String parentOf(String uri) {
        return uri.substring(0, uri.lastIndexOf('/'));
    }

    private String lastSegmentOf(String uri) {
        return uri.substring(uri.lastIndexOf('/') + 1);
    }
}
