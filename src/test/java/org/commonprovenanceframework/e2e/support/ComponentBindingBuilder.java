package org.commonprovenanceframework.e2e.support;

import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ComponentBindingBuilder {

    private static final String RUN_SUFFIX = "1a2b";

    private final String componentId;
    private String controllerId;
    private final String bundleId;
    private List<String> connectorIds = List.of();
    private List<String> versionIds;
    private List<String> describedObjectIds = List.of();
    private final Map<String, SubmissionDto> submissions = new HashMap<>();

    private ComponentBindingBuilder(String componentId) {
        this.componentId = componentId;
        this.controllerId = String.format("controller-%s", RUN_SUFFIX);
        this.bundleId = String.format("%s-%s", componentId, RUN_SUFFIX);
    }

    public static ComponentBindingBuilder binding(String componentId) {
        return new ComponentBindingBuilder(componentId);
    }

    public ComponentBindingBuilder controllerId(String controllerId) {
        this.controllerId = controllerId;
        return this;
    }

    public ComponentBindingBuilder connectorIds(String... connectorIds) {
        this.connectorIds = List.of(connectorIds);
        return this;
    }

    public ComponentBindingBuilder versionIds(String... versionIds) {
        this.versionIds = List.of(versionIds);
        return this;
    }

    public ComponentBindingBuilder describedObjectIds(String... describedObjectIds) {
        this.describedObjectIds = List.of(describedObjectIds);
        return this;
    }

    public ComponentBindingBuilder submission(String versionId, SubmissionDto submission) {
        submissions.put(versionId, submission);
        return this;
    }

    public ComponentBinding build() {
        List<String> versions = versionIds == null ? List.of(bundleId) : versionIds;
        return new ComponentBinding(componentId, controllerId, componentId, bundleId, connectorIds, versions,
                describedObjectIds, submissions);
    }
}
