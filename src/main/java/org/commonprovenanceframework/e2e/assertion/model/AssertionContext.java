package org.commonprovenanceframework.e2e.assertion.model;

import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.scenario.chain.ProvenanceChainGraph;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;

import java.util.List;
import java.util.Optional;

public record AssertionContext(
        Scenario scenario,
        ProvenanceChainGraph chain,
        List<ComponentBinding> bindings
) {

    public Optional<ComponentBinding> binding(String componentId) {
        return bindings.stream()
                .filter(binding -> binding.componentId().equals(componentId))
                .findFirst();
    }
}
