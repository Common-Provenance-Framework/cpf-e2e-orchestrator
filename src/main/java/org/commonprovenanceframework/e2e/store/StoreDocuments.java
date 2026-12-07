package org.commonprovenanceframework.e2e.store;

import org.commonprovenanceframework.e2e.common.Failures;
import org.commonprovenanceframework.e2e.organization.ControllerPlacements;
import org.commonprovenanceframework.e2e.store.client.StoreClient;
import org.commonprovenanceframework.e2e.store.client.dto.StoredDocumentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Optional;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
public class StoreDocuments {

    private final StoreClient store;
    private final ControllerPlacements placements;

    public Optional<StoredDocumentResponse> component(String controllerId, String bundleId) {
        return fetch(controllerId, bundleId, "component",
                storeUrl -> store.getDocument(storeUrl, controllerId, bundleId));
    }

    public Optional<StoredDocumentResponse> traversalInformation(String controllerId, String bundleId) {
        return fetch(controllerId, bundleId, "traversal information",
                storeUrl -> store.getTraversalInformation(storeUrl, controllerId, bundleId));
    }

    public Optional<StoredDocumentResponse> domainSpecificPart(String controllerId, String bundleId) {
        return fetch(controllerId, bundleId, "domain-specific part",
                storeUrl -> store.getDomainSpecificPart(storeUrl, controllerId, bundleId));
    }

    private Optional<StoredDocumentResponse> fetch(String controllerId, String bundleId, String part,
                                                   Function<URI, StoredDocumentResponse> request) {
        URI storeUrl = placements.organizationOf(controllerId).storeUrl();
        return Failures.quietly(String.format("Reading the %s '%s' of '%s' from the Store", part, bundleId, controllerId),
                        () -> request.apply(storeUrl))
                .filter(StoredDocumentResponse::hasGraph);
    }
}
