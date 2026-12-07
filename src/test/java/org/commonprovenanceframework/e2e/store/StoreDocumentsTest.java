package org.commonprovenanceframework.e2e.store;

import org.commonprovenanceframework.e2e.organization.ControllerPlacements;
import org.commonprovenanceframework.e2e.organization.Organization;
import org.commonprovenanceframework.e2e.store.client.StoreClient;
import org.commonprovenanceframework.e2e.store.client.dto.StoredDocumentResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StoreDocumentsTest {

    private static final URI STORE_A = URI.create("http://store-a");

    private final StoreClient store = mock(StoreClient.class);
    private final ControllerPlacements placements = new ControllerPlacements();
    private final StoreDocuments documents = new StoreDocuments(store, placements);

    @BeforeEach
    void controllerIsPlacedInOrganizationA() {
        placements.place("controller-1a2b",
                new Organization("org-a", STORE_A, URI.create("http://trusted-party-a"), List.of()));
    }

    @Test
    void component_storeServesAGraph_returnsTheDocument() {
        StoredDocumentResponse served = new StoredDocumentResponse("e30=", "token");
        when(store.getDocument(STORE_A, "controller-1a2b", "solo-head-1a2b")).thenReturn(served);

        Optional<StoredDocumentResponse> document = documents.component("controller-1a2b", "solo-head-1a2b");

        assertThat(document).contains(served);
    }

    @Test
    void component_storeAnswersWithoutAGraph_returnsEmpty() {
        String noGraph = null;
        when(store.getDocument(STORE_A, "controller-1a2b", "solo-head-1a2b"))
                .thenReturn(new StoredDocumentResponse(noGraph, "token"));

        Optional<StoredDocumentResponse> document = documents.component("controller-1a2b", "solo-head-1a2b");

        assertThat(document).isEmpty();
    }

    @Test
    void traversalInformation_storeCallFails_returnsEmpty() {
        when(store.getTraversalInformation(STORE_A, "controller-1a2b", "solo-head-1a2b"))
                .thenThrow(new IllegalStateException("connection refused"));

        Optional<StoredDocumentResponse> document = documents.traversalInformation("controller-1a2b", "solo-head-1a2b");

        assertThat(document).isEmpty();
    }
}
