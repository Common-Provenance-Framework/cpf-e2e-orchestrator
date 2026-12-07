package org.commonprovenanceframework.e2e.ingestion.model;

import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record ComponentBinding(
        String componentId,
        String controllerId,
        String bundleName,
        String bundleId,
        List<String> connectorIds,
        List<String> versionIds,
        List<String> describedObjectIds,
        Map<String, SubmissionDto> submissions
) {

    public ComponentBinding {
        submissions = Map.copyOf(submissions);
    }

    public ComponentBinding(String componentId, String controllerId, String bundleName, String bundleId,
            List<String> connectorIds, List<String> versionIds, List<String> describedObjectIds) {
        this(componentId, controllerId, bundleName, bundleId, connectorIds, versionIds, describedObjectIds, Map.of());
    }

    public ComponentBinding withVersion(String versionId, Optional<SubmissionDto> submission) {
        List<String> versions = new ArrayList<>(versionIds);
        versions.add(versionId);
        Map<String, SubmissionDto> recorded = new HashMap<>(submissions);
        submission.ifPresent(found -> recorded.put(versionId, found));
        return new ComponentBinding(componentId, controllerId, bundleName, bundleId, connectorIds,
                List.copyOf(versions), describedObjectIds, recorded);
    }

    public ComponentBinding withDescribedObject(String externalId, String versionId,
            Optional<SubmissionDto> submission) {
        List<String> described = new ArrayList<>(describedObjectIds);
        described.add(externalId);
        ComponentBinding versioned = withVersion(versionId, submission);
        return new ComponentBinding(
                componentId, controllerId, bundleName, bundleId, connectorIds,
                versioned.versionIds(), List.copyOf(described), versioned.submissions());
    }

    public String latestVersionId() {
        return versionIds.getLast();
    }
}
