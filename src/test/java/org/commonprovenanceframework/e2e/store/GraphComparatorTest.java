package org.commonprovenanceframework.e2e.store;

import org.commonprovenanceframework.e2e.store.model.GraphComparison;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class GraphComparatorTest {

    private final GraphComparator comparator =
            new GraphComparator(new CpmDocumentMapper(new ProvConstraintsValidator()));

    @Test
    void compare_identicalBytes_reportsIdenticalBytes() {
        byte[] graph = bundleWithEntity("ex", "\"ex:a\": \"1\", \"ex:b\": \"2\"");

        GraphComparison comparison = comparator.compare("b1", graph, graph);

        assertThat(comparison.identicalBytes()).isTrue();
    }

    @Test
    void compare_otherPrefixAndAttributeOrder_reportsTheSameStatements() {
        byte[] submitted = bundleWithEntity("ex", "\"ex:a\": \"1\", \"ex:b\": \"2\"");
        byte[] served = bundleWithEntity("other", "\"other:b\": \"2\", \"other:a\": \"1\"");

        GraphComparison comparison = comparator.compare("b1", submitted, served);

        assertThat(comparison.identicalBytes()).isFalse();
        assertThat(comparison.sameStatements()).isTrue();
    }

    @Test
    void compare_changedAttributeValue_listsTheChangedStatementOnBothSides() {
        byte[] submitted = bundleWithEntity("ex", "\"ex:a\": \"1\", \"ex:b\": \"2\"");
        byte[] served = bundleWithEntity("ex", "\"ex:a\": \"1\", \"ex:b\": \"3\"");

        GraphComparison comparison = comparator.compare("b1", submitted, served);

        assertThat(comparison.onlySubmitted()).hasSize(1);
        assertThat(comparison.onlyServed()).hasSize(1);
    }

    private static byte[] bundleWithEntity(String prefix, String attributes) {
        return """
                {"prefix": {"%1$s": "http://example.org/"},
                 "bundle": {"%1$s:b1": {"prefix": {"%1$s": "http://example.org/"},
                   "entity": {"%1$s:e1": {%2$s}},
                   "activity": {"%1$s:a1": {}},
                   "wasGeneratedBy": {"_:g1": {"prov:entity": "%1$s:e1", "prov:activity": "%1$s:a1"}}}}}
                """.formatted(prefix, attributes).getBytes(StandardCharsets.UTF_8);
    }
}
