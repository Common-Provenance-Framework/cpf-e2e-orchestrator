package org.commonprovenanceframework.e2e.common;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class FailuresTest {

    @Test
    void rootMessageOf_wrappedFailure_returnsTheInnermostMessage() {
        RuntimeException wrapped = new RuntimeException("outer", new IllegalStateException("store refused the bundle"));

        String message = Failures.rootMessageOf(wrapped);

        assertThat(message).isEqualTo("store refused the bundle");
    }

    @Test
    void quietly_callThatSucceeds_returnsItsResult() {
        Optional<String> result = Failures.quietly("Reading", () -> "served");

        assertThat(result).contains("served");
    }

    @Test
    void quietly_callThatThrows_returnsEmpty() {
        Optional<String> result = Failures.quietly("Reading", () -> {
            throw new IllegalStateException("no answer");
        });

        assertThat(result).isEmpty();
    }
}
