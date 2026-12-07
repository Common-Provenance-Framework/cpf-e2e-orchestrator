package org.commonprovenanceframework.e2e.store.model;

import java.util.Map;
import java.util.Optional;

public record StoredConnector(
        String id,
        Map<ConnectorAttribute, String> attributes,
        Map<ConnectorAttribute, String> references
) {

    public boolean carries(ConnectorAttribute attribute) {
        return attributes.containsKey(attribute);
    }

    public Optional<String> value(ConnectorAttribute attribute) {
        return Optional.ofNullable(attributes.get(attribute));
    }

    public Optional<String> reference(ConnectorAttribute attribute) {
        return Optional.ofNullable(references.get(attribute));
    }
}
