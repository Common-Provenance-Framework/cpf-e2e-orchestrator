package org.commonprovenanceframework.e2e.store.model;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A meta-component as it was read.
 *
 * @param bundleUri            the full identifier of the only bundle in the graph, null when the graph does
 *                             not hold exactly one bundle with no statement outside it
 * @param types                the types of every node in the graph, by full node identifier
 * @param edges                the relations in the graph
 * @param values               the other attribute values of every node in the graph
 * @param constraintViolations the PROV-CONSTRAINTS violations of the graph, empty when it is valid
 */
public record StoredMetaComponent(
        String bundleUri,
        Map<String, Set<String>> types,
        List<StoredEdge> edges,
        Set<String> values,
        List<String> constraintViolations
) {

    public boolean contains(String node) {
        return types.containsKey(node);
    }

    /**
     * Returns the full identifier of the latest version of the component that the given version belongs to.
     * The versions are the entities that specialize the first general entity that the given version
     * specializes. The latest version is the one that no other version revises. The result is empty when the
     * given version specializes no general entity, or when not exactly one version is unrevised.
     */
    public Optional<String> latestVersionOf(String version) {
        List<String> versions = causesOf(EdgeKind.SPECIALIZATION_OF, version).stream()
                .findFirst()
                .map(general -> effectsOf(EdgeKind.SPECIALIZATION_OF, general))
                .orElse(List.of());
        List<String> latest = versions.stream()
                .filter(candidate -> effectsOf(EdgeKind.WAS_REVISION_OF, candidate).stream()
                        .noneMatch(versions::contains))
                .toList();
        return latest.size() == 1 ? Optional.of(latest.getFirst()) : Optional.empty();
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
