package org.commonprovenanceframework.e2e.profile;

import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;

import java.util.List;

/**
 * A named end-to-end goal. It stands for the expectations that a scenario would otherwise write one by one.
 * Each implementation is annotated with {@link ProvenanceAssertionProfile} and builds its expectations from
 * the declared chain. So a scenario states the goal, not the list of checks.
 * <p>
 * A profile creates expectations but never runs them. A profile cannot include another profile.
 */
public interface AssertionProfile {

    /**
     * @param chain the chain that the scenario declares
     * @return the expectations that this profile checks for that chain
     */
    List<ExpectationSpec> expectationsFor(ChainUnderTest chain);
}