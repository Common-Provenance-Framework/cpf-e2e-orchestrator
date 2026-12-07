package org.commonprovenanceframework.e2e.organization;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers the organization where each registered controller was placed. Everything that the controller
 * finalized is then read from the Store and the trusted party of that organization.
 */
@Component
public class ControllerPlacements {

    private final Map<String, Organization> placements = new ConcurrentHashMap<>();

    public void place(String controllerId, Organization organization) {
        placements.put(controllerId, organization);
    }

    public Organization organizationOf(String controllerId) {
        Organization organization = placements.get(controllerId);
        if (organization == null) {
            throw new IllegalStateException(String.format("Controller '%s' was never registered", controllerId));
        }
        return organization;
    }
}
