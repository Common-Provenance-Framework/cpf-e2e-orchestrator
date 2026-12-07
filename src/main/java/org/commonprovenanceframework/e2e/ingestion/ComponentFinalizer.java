package org.commonprovenanceframework.e2e.ingestion;

import org.commonprovenanceframework.e2e.ingestion.client.OrgSimClient;
import org.commonprovenanceframework.e2e.ingestion.client.dto.GenerateChainRequest;
import org.commonprovenanceframework.e2e.ingestion.client.dto.GenerateChainResponse;
import org.commonprovenanceframework.e2e.ingestion.client.dto.LinkBundleRequest;
import org.commonprovenanceframework.e2e.ingestion.client.dto.LinkBundleResponse;
import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import org.commonprovenanceframework.e2e.scenario.chain.ConnectorAllocation;
import org.commonprovenanceframework.e2e.scenario.chain.ProvenanceChainGraph;
import org.commonprovenanceframework.e2e.scenario.model.ComponentSpec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.ingestion.model.RunScope;

@Component
@RequiredArgsConstructor
public class ComponentFinalizer {

    private static final int ONE_COMPONENT_PER_BUNDLE = 1;

    private final OrgSimClient orgSim;
    private final ConnectorAllocation allocation;

    public ComponentBinding finalizeComponent(
            ComponentSpec component,
            ProvenanceChainGraph graph,
            RunScope scope,
            Map<String, ComponentBinding> ingested
    ) {
        String controllerId = scope.scoped(component.controller());
        String bundleName = scope.scoped(component.finalization().bundleName());
        int forwardConnectors = graph.forwardConnectorsOf(component.id());

        return component.finalization().precursors() == null || component.finalization().precursors().isEmpty()
                ? beginChain(component, controllerId, bundleName, forwardConnectors)
                : continueChain(component, graph, ingested, controllerId, bundleName, forwardConnectors);
    }

    private ComponentBinding beginChain(
            ComponentSpec component,
            String controllerId,
            String bundleName,
            int forwardConnectors
    ) {
        GenerateChainRequest request = new GenerateChainRequest(
                bundleName, ONE_COMPONENT_PER_BUNDLE, forwardConnectors);
        GenerateChainResponse response = orgSim.generateChain(controllerId, request);
        GenerateChainResponse.GeneratedBundle generated = response.bundles().getFirst();
        requireRequestedConnectors(component, generated.connectorIds(), forwardConnectors);
        return new ComponentBinding(
                component.id(), controllerId, bundleName, generated.bundleId(), generated.connectorIds(),
                List.of(), List.of())
                .withVersion(generated.bundleId(), SubmissionDto.forVersion(response.submissions(), generated.bundleId()));
    }

    private ComponentBinding continueChain(
            ComponentSpec component,
            ProvenanceChainGraph graph,
            Map<String, ComponentBinding> ingested,
            String controllerId,
            String bundleName,
            int forwardConnectors
    ) {
        List<LinkBundleRequest.Source> sources = new ArrayList<>();
        for (String precursor : component.finalization().precursors()) {
            ComponentBinding binding = ingested.get(precursor);
            sources.add(new LinkBundleRequest.Source(
                    binding.controllerId(),
                    binding.bundleId(),
                    connectorConsumedBy(component, precursor, graph, binding),
                    binding.latestVersionId()));
        }

        LinkBundleRequest request = new LinkBundleRequest(bundleName, forwardConnectors, sources);
        LinkBundleResponse response = orgSim.link(controllerId, request);
        for (String precursor : component.finalization().precursors()) {
            ComponentBinding binding = ingested.get(precursor);
            if (response.sourceVersions().containsKey(binding.bundleId())) {
                String version = response.sourceVersions().get(binding.bundleId());
                ingested.put(precursor, binding.withVersion(
                        version, SubmissionDto.forVersion(response.submissions(), version)));
            }
        }

        requireRequestedConnectors(component, response.connectorIds(), forwardConnectors);
        return new ComponentBinding(
                component.id(), controllerId, bundleName, response.bundleId(), response.connectorIds(),
                List.of(), List.of())
                .withVersion(response.bundleId(), SubmissionDto.forVersion(response.submissions(), response.bundleId()));
    }

    private String connectorConsumedBy(
            ComponentSpec component, String precursor, ProvenanceChainGraph graph, ComponentBinding binding) {
        return allocation.consumedBy(component.id(), precursor, graph, binding.connectorIds())
                .orElseThrow(() -> new IllegalStateException(String.format(
                        "Component '%s' consumes a forward connector of '%s', which finalized only %d.",
                        component.id(), precursor, binding.connectorIds().size())));
    }

    private void requireRequestedConnectors(ComponentSpec component, List<String> connectorIds, int requested) {
        int returned = connectorIds == null ? 0 : connectorIds.size();
        if (returned != requested) {
            throw new IllegalStateException(String.format(
                    "org-sim returned %d forward connector(s) for component '%s' where %d were requested",
                    returned, component.id(), requested));
        }
    }
}
