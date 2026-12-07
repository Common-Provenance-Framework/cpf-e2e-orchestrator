package org.commonprovenanceframework.e2e.profile;

import java.util.List;

/**
 * The shape of the provenance chain that a scenario declares, as a profile can see it. A profile builds its
 * expectations from the declared chain, not from what was stored. So a component that ingestion never created
 * still appears in the report and does not silently disappear.
 */
public interface ChainUnderTest {

    /**
     * @return every declared component, oldest first
     */
    List<String> components();

    /**
     * @param component the component to look up
     * @return the components this one was finalized from, empty when it starts a chain
     */
    List<String> precursorsOf(String component);

    /**
     * @param component the component to look up
     * @return how many versions the declared chain gives the component. This is one for the component itself,
     *         one for each generated described object, and one for each component finalized from it.
     */
    int versionsOf(String component);
}