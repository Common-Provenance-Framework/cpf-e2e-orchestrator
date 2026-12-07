package org.commonprovenanceframework.e2e.scenario.load;

import tools.jackson.databind.DatabindException;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLocation;

public class ScenarioParseException extends RuntimeException {

    public ScenarioParseException(ScenarioLocation location, Throwable cause) {
        super(describe(location, cause), cause);
    }

    private static String describe(ScenarioLocation location, Throwable cause) {
        if (cause instanceof DatabindException databind) {
            return String.format(
                    "%s (%s): %s",
                    location.describe(), databind.getPathReference(), databind.getOriginalMessage());
        }
        return String.format("%s: %s", location.describe(), cause.getMessage());
    }
}
