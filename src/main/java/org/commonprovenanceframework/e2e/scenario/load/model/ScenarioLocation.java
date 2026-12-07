package org.commonprovenanceframework.e2e.scenario.load.model;

import org.springframework.core.io.Resource;

public record ScenarioLocation(String id, String root, Resource descriptor) {

    public String describe() {
        return String.format("%s/%s", root, descriptor.getFilename());
    }
}