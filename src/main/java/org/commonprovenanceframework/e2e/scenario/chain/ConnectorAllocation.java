package org.commonprovenanceframework.e2e.scenario.chain;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class ConnectorAllocation {

    public Optional<String> consumedBy(
            String component,
            String precursor,
            ProvenanceChainGraph chain,
            List<String> precursorConnectors
    ) {
        int position = chain.successorsOf(precursor).indexOf(component);
        if (position < 0 || position >= precursorConnectors.size()) {
            return Optional.empty();
        }
        return Optional.of(precursorConnectors.get(position));
    }
}
