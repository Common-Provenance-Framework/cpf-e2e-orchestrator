package org.commonprovenanceframework.e2e.profile;

import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;

/**
 * Turns the typed arguments that a profile builds into the expectation that a scenario would write by hand. A
 * profile names a check only by its published type. It never knows how arguments are bound, which checks
 * exist, or how they run.
 */
public interface ExpectationFactory {

    /**
     * @param type      the type that the check is registered under
     * @param name      the name of this expectation in the report
     * @param arguments the arguments record that the named check declares
     * @return the expectation, ready to run together with hand-written ones
     */
    ExpectationSpec of(String type, String name, Object arguments);
}