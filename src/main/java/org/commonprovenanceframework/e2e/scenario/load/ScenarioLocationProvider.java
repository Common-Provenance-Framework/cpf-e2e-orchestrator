package org.commonprovenanceframework.e2e.scenario.load;

import java.util.List;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLocation;

/**
 * Finds the scenario folders that this instance can use.
 */
public interface ScenarioLocationProvider {

    /**
     * Finds every available scenario folder.
     *
     * @return the found locations, ordered by id, empty when there are none
     */
    List<ScenarioLocation> locations();
}
