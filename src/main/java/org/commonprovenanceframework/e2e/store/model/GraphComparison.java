package org.commonprovenanceframework.e2e.store.model;

import java.util.List;

public record GraphComparison(boolean identicalBytes, List<String> onlySubmitted, List<String> onlyServed) {

    public boolean sameStatements() {
        return onlySubmitted.isEmpty() && onlyServed.isEmpty();
    }
}
