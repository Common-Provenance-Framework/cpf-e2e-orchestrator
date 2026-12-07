package org.commonprovenanceframework.e2e.ingestion.client;

import org.commonprovenanceframework.e2e.ingestion.client.dto.GenerateChainRequest;
import org.commonprovenanceframework.e2e.ingestion.client.dto.GenerateChainResponse;
import org.commonprovenanceframework.e2e.ingestion.client.dto.LinkBundleRequest;
import org.commonprovenanceframework.e2e.ingestion.client.dto.LinkBundleResponse;
import org.commonprovenanceframework.e2e.ingestion.client.dto.PopulateBundleRequest;
import org.commonprovenanceframework.e2e.ingestion.client.dto.PopulateBundleResponse;
import org.commonprovenanceframework.e2e.ingestion.client.dto.RegisterControllerRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Controls the organization simulator, which plays the provenance controllers of a scenario.
 */
@FeignClient(name = "orgSim", url = "${clients.org-sim.base-url}", configuration = OrgSimClientConfiguration.class)
public interface OrgSimClient {

    /**
     * Registers a provenance controller and sets up its signing identity.
     *
     * @param request the controller identifier and its certificate data
     */
    @PostMapping("/api/v1/organizations")
    void register(@RequestBody RegisterControllerRequest request);

    /**
     * Finalizes a component that starts a provenance chain.
     *
     * @param organizationId the controller that finalizes the component
     * @param request        the bundle name and the number of forward connectors to create
     * @return the stored bundle and its forward connectors
     */
    @PostMapping("/api/v1/organizations/{organizationId}/chains")
    GenerateChainResponse generateChain(
            @PathVariable String organizationId, @RequestBody GenerateChainRequest request);

    /**
     * Finalizes a component that continues a provenance chain from one or more precursors.
     *
     * @param organizationId the controller that finalizes the component
     * @param request        the bundle name, the number of forward connectors and the precursor connectors
     *                       used
     * @return the stored bundle and its forward connectors, and the new version of each precursor that was
     *         stored when the forward link was added to it
     */
    @PostMapping("/api/v1/organizations/{organizationId}/bundles/link")
    LinkBundleResponse link(@PathVariable String organizationId, @RequestBody LinkBundleRequest request);

    /**
     * Adds a described object to the domain-specific part of a component that is already stored. This signs
     * the component again and stores it as a new version.
     *
     * @param organizationId the controller that owns the component
     * @param request        the target connector and the described object to add
     * @return the identifier of the new version
     */
    @PostMapping("/api/v1/organizations/{organizationId}/bundles/populate")
    PopulateBundleResponse populate(@PathVariable String organizationId, @RequestBody PopulateBundleRequest request);
}
