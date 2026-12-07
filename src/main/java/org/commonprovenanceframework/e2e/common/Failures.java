package org.commonprovenanceframework.e2e.common;

import lombok.extern.slf4j.Slf4j;

import java.util.Optional;
import java.util.function.Supplier;

@Slf4j
public final class Failures {

    private Failures() {
    }

    public static String rootMessageOf(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }

    public static <T> Optional<T> quietly(String attempt, Supplier<T> call) {
        try {
            return Optional.ofNullable(call.get());
        } catch (RuntimeException e) {
            log.debug("{} failed: {}", attempt, e.getMessage());
            return Optional.empty();
        }
    }
}
