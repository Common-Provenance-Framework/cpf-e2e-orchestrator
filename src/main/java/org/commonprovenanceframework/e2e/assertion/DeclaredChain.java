package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.profile.ChainUnderTest;
import org.commonprovenanceframework.e2e.scenario.chain.ProvenanceChainGraph;

import java.util.List;

public record DeclaredChain(ProvenanceChainGraph graph) implements ChainUnderTest {

    @Override
    public List<String> components() {
        return graph.order();
    }

    @Override
    public List<String> precursorsOf(String component) {
        return graph.precursorsOf(component);
    }

    @Override
    public int versionsOf(String component) {
        return graph.versionsOf(component);
    }
}