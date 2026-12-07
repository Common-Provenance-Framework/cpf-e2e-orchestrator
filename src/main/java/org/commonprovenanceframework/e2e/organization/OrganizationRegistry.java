package org.commonprovenanceframework.e2e.organization;

import org.commonprovenanceframework.e2e.scenario.model.ProvenanceController;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class OrganizationRegistry {

    private final List<Organization> organizations;

    public OrganizationRegistry(OrganizationProperties properties) {
        this.organizations = List.copyOf(properties.organizations());
        organizations.forEach(organization -> log.info(
                "Registered organization '{}' with store {} and trusted party {}",
                organization.id(), organization.storeUrl(), organization.trustedPartyUrl()));
    }

    public List<Organization> all() {
        return organizations;
    }

    public int size() {
        return organizations.size();
    }

    /**
     * Gives every controller one of the registered organizations, in order. When the controllers name their
     * organizations, these names are the scenario's own labels. The first label used gets the first
     * registered organization, and controllers with the same label share it. When no controller names an
     * organization, the first declared controller gets the first registered organization.
     *
     * @return the organization of each controller, by controller id, in declaration order
     */
    public Map<String, Organization> assign(Scenario scenario) {
        List<ProvenanceController> controllers = scenario.provenanceControllers();
        boolean named = controllers.stream().allMatch(controller -> controller.organization() != null);
        if (!named && controllers.stream().anyMatch(controller -> controller.organization() != null)) {
            throw new IllegalArgumentException("Either every controller names its organization or none does");
        }

        Map<String, Organization> byName = new LinkedHashMap<>();
        Map<String, Organization> assignment = new LinkedHashMap<>();
        for (ProvenanceController controller : controllers) {
            // Unnamed, every controller is an organization of its own.
            String name = named ? controller.organization() : controller.id();
            if (!byName.containsKey(name)) {
                if (byName.size() == organizations.size()) {
                    throw new IllegalArgumentException(String.format(
                            "The scenario needs more than the %d registered organizations", organizations.size()));
                }
                byName.put(name, organizations.get(byName.size()));
            }
            assignment.put(controller.id(), byName.get(name));
        }
        return Collections.unmodifiableMap(assignment);
    }
}
