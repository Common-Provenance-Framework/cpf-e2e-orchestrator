package org.commonprovenanceframework.e2e.support;

import org.commonprovenanceframework.e2e.store.model.ConnectorAttribute;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;

import java.util.EnumMap;
import java.util.Map;

public final class StoredConnectorBuilder {

    private final String id;
    private final Map<ConnectorAttribute, String> attributes = new EnumMap<>(ConnectorAttribute.class);
    private final Map<ConnectorAttribute, String> references = new EnumMap<>(ConnectorAttribute.class);

    private StoredConnectorBuilder(String id) {
        this.id = id;
    }

    public static StoredConnectorBuilder connector(String id) {
        return new StoredConnectorBuilder(id);
    }

    public StoredConnectorBuilder attribute(ConnectorAttribute attribute, String value) {
        attributes.put(attribute, value);
        return this;
    }

    public StoredConnectorBuilder reference(ConnectorAttribute attribute, String identifier) {
        references.put(attribute, identifier);
        return this;
    }

    public StoredConnector build() {
        return new StoredConnector(id, Map.copyOf(attributes), Map.copyOf(references));
    }
}
