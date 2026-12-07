package org.commonprovenanceframework.e2e.assertion.model;

/**
 * The result of one check.
 */
public sealed interface AssertionOutcome {

    static AssertionOutcome passed(String expected) {
        return new Passed(expected);
    }

    static AssertionOutcome failed(String expected, String actual, String reason) {
        return new Failed(expected, actual, reason);
    }

    static AssertionOutcome skipped(String reason) {
        return new Skipped(reason);
    }

    /**
     * The chain has what the scenario requires.
     *
     * @param expected what was required
     */
    record Passed(String expected) implements AssertionOutcome {
    }

    /**
     * The chain does not have what the scenario requires.
     *
     * @param expected what was required
     * @param actual   what the chain has instead
     * @param reason   why the two differ
     */
    record Failed(String expected, String actual, String reason) implements AssertionOutcome {
    }

    /**
     * The check did not run. Either a documented condition means it does not apply, or an earlier failure
     * stopped it.
     *
     * @param reason the condition that applies, or the earlier failure that stopped the check
     */
    record Skipped(String reason) implements AssertionOutcome {
    }
}
