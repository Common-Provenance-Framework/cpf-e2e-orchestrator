package org.commonprovenanceframework.e2e.scenario.chain;

import org.commonprovenanceframework.e2e.scenario.model.ComponentSpec;
import org.commonprovenanceframework.e2e.scenario.model.Finalization;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProvenanceChainGraphTest {

    @Test
    void describedObjectsOf_threePartyChain_sumsTheGeneratedCountsOfEachComponent() {
        List<ComponentSpec> components = ScenarioFixtures.testScenario("three-party-chain").ingestion().components();

        ProvenanceChainGraph graph = ProvenanceChainGraph.of(components);

        assertThat(graph.describedObjectsOf("sample-acquisition-1")).isEqualTo(1);
        assertThat(graph.describedObjectsOf("sample-processing-1")).isEqualTo(2);
        assertThat(graph.describedObjectsOf("preprocessing-training")).isEqualTo(2);
        assertThat(graph.describedObjectsOf("sample-processing-2")).isZero();
        assertThat(graph.describedObjectsOf("ai-training")).isZero();
    }

    @Test
    void forwardConnectorsOf_headDeclaringNone_requestsOnePerSuccessor() {
        ComponentSpec headDeclaringNone = new ComponentSpec("head", "org", null,
                new Finalization(Finalization.Origin.CHAIN_HEAD, "head-bundle", List.of(), null), List.of());

        ProvenanceChainGraph graph = ProvenanceChainGraph.of(
                List.of(headDeclaringNone, link("first-successor"), link("second-successor")));

        assertThat(graph.forwardConnectorsOf("head")).isEqualTo(2);
    }

    private static ComponentSpec link(String id) {
        return new ComponentSpec(id, "org", null,
                new Finalization(Finalization.Origin.LINK, id + "-bundle", List.of("head"), null), List.of());
    }
}
