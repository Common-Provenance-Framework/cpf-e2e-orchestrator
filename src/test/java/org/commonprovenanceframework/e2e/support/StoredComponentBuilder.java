package org.commonprovenanceframework.e2e.support;

import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;
import org.commonprovenanceframework.e2e.store.model.StoredEdge;
import org.commonprovenanceframework.e2e.store.model.StoredNode;

import java.util.List;

public final class StoredComponentBuilder {

    private final String bundleId;
    private String bundleUri;
    private List<StoredNode> nodes = List.of();
    private List<StoredEdge> edges = List.of();
    private List<StoredConnector> mainActivities = List.of();
    private List<StoredConnector> backwardConnectors = List.of();
    private List<StoredConnector> forwardConnectors = List.of();
    private List<StoredConnector> specForwardConnectors = List.of();

    private StoredComponentBuilder(String bundleId) {
        this.bundleId = bundleId;
        this.bundleUri = String.format("http://store/ns/%s", bundleId);
    }

    public static StoredComponentBuilder storedComponent(String bundleId) {
        return new StoredComponentBuilder(bundleId);
    }

    public StoredComponentBuilder bundleUri(String bundleUri) {
        this.bundleUri = bundleUri;
        return this;
    }

    public StoredComponentBuilder nodes(StoredNode... nodes) {
        this.nodes = List.of(nodes);
        return this;
    }

    public StoredComponentBuilder edges(StoredEdge... edges) {
        this.edges = List.of(edges);
        return this;
    }

    public StoredComponentBuilder mainActivities(StoredConnector... mainActivities) {
        this.mainActivities = List.of(mainActivities);
        return this;
    }

    public StoredComponentBuilder backwardConnectors(StoredConnector... backwardConnectors) {
        this.backwardConnectors = List.of(backwardConnectors);
        return this;
    }

    public StoredComponentBuilder forwardConnectors(StoredConnector... forwardConnectors) {
        this.forwardConnectors = List.of(forwardConnectors);
        return this;
    }

    public StoredComponentBuilder specForwardConnectors(StoredConnector... specForwardConnectors) {
        this.specForwardConnectors = List.of(specForwardConnectors);
        return this;
    }

    public StoredComponent build() {
        return new StoredComponent(bundleId, bundleUri, nodes, edges, mainActivities, backwardConnectors,
                forwardConnectors, specForwardConnectors);
    }
}
