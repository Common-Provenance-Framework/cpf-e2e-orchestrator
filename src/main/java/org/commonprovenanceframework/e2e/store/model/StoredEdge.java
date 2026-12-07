package org.commonprovenanceframework.e2e.store.model;

public record StoredEdge(
        EdgeKind kind,
        String effect,
        String cause
) {
}
