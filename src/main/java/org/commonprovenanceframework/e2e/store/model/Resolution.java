package org.commonprovenanceframework.e2e.store.model;

/**
 * The result of requesting a full identifier.
 *
 * @param <T> the kind of content that the answer is read as
 */
public sealed interface Resolution<T> {

    /**
     * The identifier answered with a graph of exactly one bundle, read as the given content.
     */
    record Found<T>(T content) implements Resolution<T> {
    }

    /**
     * The answer was not found, or the identifier is not an absolute address, so it was not requested.
     */
    record NotFound<T>() implements Resolution<T> {
    }

    /**
     * The request got an error status other than not found, or no answer. The observation says which.
     */
    record ServiceFailed<T>(String observation) implements Resolution<T> {
    }

    /**
     * The identifier answered with something that cannot be read as the content. The reason says why.
     */
    record Unreadable<T>(String reason) implements Resolution<T> {
    }
}
