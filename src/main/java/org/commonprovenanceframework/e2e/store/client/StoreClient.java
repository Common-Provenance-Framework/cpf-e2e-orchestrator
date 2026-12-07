package org.commonprovenanceframework.e2e.store.client;

import org.commonprovenanceframework.e2e.store.client.dto.StoredDocumentResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.net.URI;

/**
 * Reads finalized provenance components from the Store, which is part of the system under test. Every call
 * names the Store it goes to, so the client's own URL is never used.
 */
@FeignClient(name = "provenanceStore", url = "http://provenance-store.invalid")
public interface StoreClient {

    /**
     * Reads a whole component.
     *
     * @param store          the Store that holds the component
     * @param organizationId the provenance controller that finalized the component
     * @param identifier     the component identifier
     * @return the base64-encoded provenance graph and its non-repudiation token
     */
    @GetMapping("/api/v1/organizations/{organizationId}/documents/{identifier}")
    StoredDocumentResponse getDocument(
            URI store,
            @PathVariable String organizationId,
            @PathVariable String identifier
    );

    /**
     * Reads only the traversal information of a component.
     *
     * @param store          the Store that holds the component
     * @param organizationId the provenance controller that finalized the component
     * @param identifier     the component identifier
     * @return the base64-encoded traversal information
     */
    @GetMapping("/api/v1/organizations/{organizationId}/documents/{identifier}/backbone")
    StoredDocumentResponse getTraversalInformation(
            URI store,
            @PathVariable String organizationId,
            @PathVariable String identifier
    );

    /**
     * Reads only the domain-specific part of a component.
     *
     * @param store          the Store that holds the component
     * @param organizationId the provenance controller that finalized the component
     * @param identifier     the component identifier
     * @return the base64-encoded domain-specific part
     */
    @GetMapping("/api/v1/organizations/{organizationId}/documents/{identifier}/domain-specific")
    StoredDocumentResponse getDomainSpecificPart(
            URI store,
            @PathVariable String organizationId,
            @PathVariable String identifier
    );
}
