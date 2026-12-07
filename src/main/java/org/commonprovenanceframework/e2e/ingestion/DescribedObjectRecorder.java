package org.commonprovenanceframework.e2e.ingestion;

import org.commonprovenanceframework.e2e.ingestion.client.OrgSimClient;
import org.commonprovenanceframework.e2e.ingestion.client.dto.PopulateBundleRequest;
import org.commonprovenanceframework.e2e.ingestion.client.dto.PopulateBundleResponse;
import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import org.commonprovenanceframework.e2e.scenario.model.ComponentSpec;
import org.commonprovenanceframework.e2e.scenario.model.DescribedObject;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.ingestion.model.RunScope;
import org.commonprovenanceframework.e2e.ingestion.model.SkippedDescribedObject;

@Component
@RequiredArgsConstructor
public class DescribedObjectRecorder {

    private static final int ONE_ENTITY = 1;

    private final OrgSimClient orgSim;

    public List<SkippedDescribedObject> record(
            ComponentSpec component, RunScope scope, Map<String, ComponentBinding> ingested) {
        List<SkippedDescribedObject> skipped = new ArrayList<>();
        if (component.describedObjects() == null) {
            return skipped;
        }

        for (DescribedObject describedObject : component.describedObjects()) {
            switch (describedObject) {
                case DescribedObject.Generated generated ->
                        populate(component.id(), scope, ingested, generated);
                // TODO: Well... add support
                case DescribedObject.FileBacked fileBacked -> skipped.add(new SkippedDescribedObject(
                        component.id(), fileBacked.type(),
                        "File-backed described objects are not supported by the generator yet."));
            }
        }
        return skipped;
    }

    private void populate(
            String componentId, RunScope scope, Map<String, ComponentBinding> ingested,
            DescribedObject.Generated generated) {
        for (int n = 1; n <= generated.count(); n++) {
            ComponentBinding binding = ingested.get(componentId);
            String externalId = scope.scoped(String.format("%s-%s-%d", componentId, generated.type(), n));
            PopulateBundleRequest request = new PopulateBundleRequest(
                    binding.latestVersionId(),
                    binding.connectorIds().getFirst(),
                    generated.type(),
                    ONE_ENTITY,
                    externalId);
            PopulateBundleResponse response = orgSim.populate(binding.controllerId(), request);
            ingested.put(componentId, binding.withDescribedObject(externalId, response.versionId(),
                    SubmissionDto.forVersion(response.submissions(), response.versionId())));
        }
    }
}
