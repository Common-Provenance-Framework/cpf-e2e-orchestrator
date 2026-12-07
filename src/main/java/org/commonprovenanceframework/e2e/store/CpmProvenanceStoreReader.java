package org.commonprovenanceframework.e2e.store;

import org.commonprovenanceframework.e2e.store.client.dto.StoredDocumentResponse;
import org.commonprovenanceframework.e2e.store.model.GraphComparison;
import org.commonprovenanceframework.e2e.store.model.Resolution;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredMetaComponent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CpmProvenanceStoreReader implements ProvenanceStoreReader {

    private static final String NOT_A_SINGLE_BUNDLE = "the graph is not a single bundle";

    private final StoreDocuments documents;
    private final CpmDocumentMapper mapper;
    private final GraphComparator comparator;
    private final RestClient identifiers = RestClient.create();

    @Override
    public Optional<StoredComponent> readComponent(String controllerId, String bundleId) {
        return documents.component(controllerId, bundleId).map(response -> parseComponent(bundleId, response.graph()));
    }

    @Override
    public StoredComponent parseComponent(String bundleId, String encodedGraph) {
        return mapper.componentOf(bundleId, mapper.decode(bundleId, encodedGraph));
    }

    @Override
    public Optional<GraphComparison> compareWithServed(String controllerId, String bundleId, String submittedGraph) {
        return documents.component(controllerId, bundleId).map(response -> comparator.compare(bundleId,
                mapper.bytesOf(bundleId, submittedGraph), mapper.bytesOf(bundleId, response.graph())));
    }

    @Override
    public Optional<StoredComponent> readTraversalInformation(String controllerId, String bundleId) {
        return documents.traversalInformation(controllerId, bundleId)
                .map(response -> parseComponent(bundleId, response.graph()));
    }

    @Override
    public Optional<StoredComponent> readComponentAt(String address) {
        return switch (fetch(address)) {
            case Resolution.Found<String> found -> Optional.of(parseComponent(address, found.content()));
            case Resolution.NotFound<String> notFound -> Optional.empty();
            case Resolution.ServiceFailed<String> failed -> Optional.empty();
            case Resolution.Unreadable<String> unreadable -> Optional.empty();
        };
    }

    @Override
    public Resolution<StoredMetaComponent> resolveMetaComponent(String identifier) {
        return switch (fetch(identifier)) {
            case Resolution.Found<String> found -> metaComponentOf(identifier, found.content());
            case Resolution.NotFound<String> notFound -> new Resolution.NotFound<>();
            case Resolution.ServiceFailed<String> failed -> new Resolution.ServiceFailed<>(failed.observation());
            case Resolution.Unreadable<String> unreadable -> new Resolution.Unreadable<>(unreadable.reason());
        };
    }

    private Resolution<StoredMetaComponent> metaComponentOf(String identifier, String graph) {
        try {
            StoredMetaComponent meta = mapper.metaComponentOf(mapper.decode(identifier, graph));
            return meta.bundleUri() == null
                    ? new Resolution.Unreadable<>(NOT_A_SINGLE_BUNDLE)
                    : new Resolution.Found<>(meta);
        } catch (UnreadableComponentException e) {
            return new Resolution.Unreadable<>(e.reason());
        }
    }

    private Resolution<String> fetch(String identifier) {
        URI address;
        try {
            address = new URI(identifier);
        } catch (URISyntaxException e) {
            return new Resolution.NotFound<>();
        }
        if (!address.isAbsolute()) {
            return new Resolution.NotFound<>();
        }

        StoredDocumentResponse response;
        try {
            response = identifiers.get().uri(address).retrieve().body(StoredDocumentResponse.class);
        } catch (RestClientResponseException e) {
            return e.getStatusCode().value() == 404
                    ? new Resolution.NotFound<>()
                    : new Resolution.ServiceFailed<>(String.format("answered %d", e.getStatusCode().value()));
        } catch (ResourceAccessException e) {
            return new Resolution.ServiceFailed<>(String.format("gave no answer: %s", e.getMessage()));
        } catch (RestClientException e) {
            return new Resolution.Unreadable<>("the answer is not a document");
        } catch (RuntimeException e) {
            return new Resolution.ServiceFailed<>(String.format("gave no answer: %s", e.getMessage()));
        }

        if (response == null || response.graph() == null || response.graph().isBlank()) {
            return new Resolution.Unreadable<>("the answer holds no graph");
        }
        return new Resolution.Found<>(response.graph());
    }
}
