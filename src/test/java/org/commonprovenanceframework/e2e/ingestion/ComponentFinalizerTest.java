package org.commonprovenanceframework.e2e.ingestion;

import org.commonprovenanceframework.e2e.ingestion.client.OrgSimClient;
import org.commonprovenanceframework.e2e.ingestion.client.dto.GenerateChainRequest;
import org.commonprovenanceframework.e2e.ingestion.client.dto.GenerateChainResponse;
import org.commonprovenanceframework.e2e.ingestion.client.dto.GenerateChainResponse.GeneratedBundle;
import org.commonprovenanceframework.e2e.ingestion.client.dto.LinkBundleRequest;
import org.commonprovenanceframework.e2e.ingestion.client.dto.LinkBundleResponse;
import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.ingestion.model.RunScope;
import org.commonprovenanceframework.e2e.scenario.chain.ConnectorAllocation;
import org.commonprovenanceframework.e2e.scenario.chain.ProvenanceChainGraph;
import org.commonprovenanceframework.e2e.scenario.model.ComponentSpec;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ComponentFinalizerTest {

    private final OrgSimClient orgSim = mock(OrgSimClient.class);
    private final ComponentFinalizer finalizer = new ComponentFinalizer(orgSim, new ConnectorAllocation());

    private final List<ComponentSpec> components = ScenarioFixtures.testScenario("single-link").ingestion().components();
    private final ComponentSpec precursor = components.get(0);
    private final ComponentSpec successor = components.get(1);
    private final ProvenanceChainGraph chain = ProvenanceChainGraph.of(components);
    private final RunScope scope = new RunScope("1a2b");

    @Test
    void finalizeComponent_chainHead_generatesTheChainAndRecordsItsSubmission() {
        SubmissionDto precursorSubmission = submission("storage:precursor-1a2b");
        when(orgSim.generateChain(any(), any())).thenReturn(new GenerateChainResponse(
                List.of(new GeneratedBundle("precursor-1a2b", List.of("precursor-connector"))),
                List.of(precursorSubmission)));

        ComponentBinding finalized = finalizer.finalizeComponent(precursor, chain, scope, new HashMap<>());

        verify(orgSim).generateChain("link-org-1a2b", new GenerateChainRequest("precursorBundle-1a2b", 1, 1));
        assertThat(finalized.versionIds()).containsExactly("precursor-1a2b");
        assertThat(finalized.submissions()).isEqualTo(Map.of("precursor-1a2b", precursorSubmission));
    }

    @Test
    void finalizeComponent_link_consumesThePrecursorConnectorAndRecordsItsNewVersion() {
        Map<String, ComponentBinding> ingested = new HashMap<>(Map.of("precursor", binding("precursor")
                .controllerId("link-org-1a2b")
                .connectorIds("precursor-connector")
                .build()));
        SubmissionDto successorSubmission = submission("storage:successor-1a2b");
        SubmissionDto precursorNewVersionSubmission = submission("storage:precursor-1a2b-v2");
        when(orgSim.link(any(), any())).thenReturn(new LinkBundleResponse("successor-1a2b",
                List.of("successor-connector"), Map.of("precursor-1a2b", "precursor-1a2b-v2"),
                List.of(successorSubmission, precursorNewVersionSubmission)));

        ComponentBinding finalized = finalizer.finalizeComponent(successor, chain, scope, ingested);

        verify(orgSim).link("link-org-1a2b", new LinkBundleRequest("successorBundle-1a2b", 1, List.of(
                new LinkBundleRequest.Source("link-org-1a2b", "precursor-1a2b", "precursor-connector",
                        "precursor-1a2b"))));
        assertThat(finalized.submissions()).isEqualTo(Map.of("successor-1a2b", successorSubmission));
        assertThat(ingested.get("precursor").versionIds()).containsExactly("precursor-1a2b", "precursor-1a2b-v2");
        assertThat(ingested.get("precursor").submissions())
                .isEqualTo(Map.of("precursor-1a2b-v2", precursorNewVersionSubmission));
    }

    @Test
    void finalizeComponent_orgSimReturnsMoreConnectorsThanRequested_fails() {
        when(orgSim.generateChain(any(), any())).thenReturn(new GenerateChainResponse(
                List.of(new GeneratedBundle("precursor-1a2b", List.of("precursor-connector-1", "precursor-connector-2"))),
                List.of()));

        assertThatThrownBy(() -> finalizer.finalizeComponent(precursor, chain, scope, new HashMap<>()))
                .isInstanceOf(IllegalStateException.class);
    }

    private static SubmissionDto submission(String bundleId) {
        return new SubmissionDto(bundleId, "{}", 201, null);
    }
}
