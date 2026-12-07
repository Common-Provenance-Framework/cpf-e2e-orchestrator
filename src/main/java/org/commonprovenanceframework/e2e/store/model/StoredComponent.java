package org.commonprovenanceframework.e2e.store.model;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public record StoredComponent(
        String bundleId,
        String bundleUri,
        List<StoredNode> nodes,
        List<StoredEdge> edges,
        List<StoredConnector> mainActivities,
        List<StoredConnector> backwardConnectors,
        List<StoredConnector> forwardConnectors,
        List<StoredConnector> specForwardConnectors
) {

    public Optional<StoredConnector> connector(String connectorId) {
        return Stream.of(backwardConnectors, forwardConnectors, specForwardConnectors)
                .flatMap(List::stream)
                .filter(connector -> connector.id().equals(connectorId))
                .findFirst();
    }

    /**
     * Returns the full identifier of the meta-component that the first main activity names in its
     * referencedMetaBundleId. It is empty when the component has no main activity, or when that attribute
     * does not hold a qualified name.
     */
    public Optional<String> mainActivityMetaBundleId() {
        return mainActivities.stream()
                .findFirst()
                .flatMap(activity -> activity.reference(ConnectorAttribute.REFERENCED_META_BUNDLE_ID));
    }

    public List<String> connectorIds(List<StoredConnector> connectors) {
        return connectors.stream().map(StoredConnector::id).toList();
    }

    public Optional<StoredNode> node(String id) {
        return nodes.stream().filter(node -> node.id().equals(id)).findFirst();
    }

    public boolean hasEdge(EdgeKind kind, String effect, String cause) {
        return edges.stream().anyMatch(edge -> edge.kind() == kind
                && effect.equals(edge.effect())
                && cause.equals(edge.cause()));
    }

    public List<String> causesOf(EdgeKind kind, String effect) {
        return edges.stream()
                .filter(edge -> edge.kind() == kind && effect.equals(edge.effect()))
                .map(StoredEdge::cause)
                .distinct()
                .toList();
    }

    public List<String> effectsOf(EdgeKind kind, String cause) {
        return edges.stream()
                .filter(edge -> edge.kind() == kind && cause.equals(edge.cause()))
                .map(StoredEdge::effect)
                .distinct()
                .toList();
    }
}
