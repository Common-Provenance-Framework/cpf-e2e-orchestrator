package org.commonprovenanceframework.e2e.store.model;

import java.util.Map;
import java.util.Set;

public record StoredNode(
        String id,
        Set<NodeKind> kinds,
        Set<String> cpmTypes,
        Map<String, Set<String>> cpmAttributes
) {

    public StoredNode {
        if (kinds.isEmpty()) {
            throw new IllegalArgumentException(String.format("Node '%s' declares no PROV kind.", id));
        }
        kinds = Set.copyOf(kinds);
    }

    public Set<String> attribute(String name) {
        return cpmAttributes.getOrDefault(name, Set.of());
    }
}
