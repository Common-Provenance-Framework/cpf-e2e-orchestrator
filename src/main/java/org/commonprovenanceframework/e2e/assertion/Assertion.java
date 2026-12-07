package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;

/**
 * A single check on a stored provenance chain. Each implementation is annotated with
 * {@link ProvenanceAssertion}. It declares its arguments as a record and gets its services through its
 * constructor.
 *
 * @param <A> the arguments the check needs, taken from the scenario
 */
public interface Assertion<A> {

    /**
     * @return the record type that the arguments of the scenario are bound to
     */
    Class<A> argumentType();

    /**
     * Runs the check on the ingested chain.
     *
     * @param arguments what the scenario, or the profile that created this check, asks for
     * @param context   the scenario, its chain and the components that ingestion stored
     * @return the result, never null
     */
    AssertionOutcome assertThat(A arguments, AssertionContext context);
}
