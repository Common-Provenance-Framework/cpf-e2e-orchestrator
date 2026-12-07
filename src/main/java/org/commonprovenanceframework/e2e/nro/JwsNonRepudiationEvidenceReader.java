package org.commonprovenanceframework.e2e.nro;

import org.commonprovenanceframework.e2e.common.Failures;
import org.commonprovenanceframework.e2e.nro.client.TrustedPartyClient;
import org.commonprovenanceframework.e2e.nro.client.dto.RegisteredOrganizationResponse;
import org.commonprovenanceframework.e2e.nro.client.dto.SignatureVerificationRequest;
import org.commonprovenanceframework.e2e.nro.client.dto.TrustedPartyDocumentResponse;
import org.commonprovenanceframework.e2e.nro.client.dto.TrustedPartyInfoResponse;
import org.commonprovenanceframework.e2e.nro.model.CertificateValidity;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.commonprovenanceframework.e2e.nro.model.TrustedPartyIdentity;
import org.commonprovenanceframework.e2e.organization.ControllerPlacements;
import org.commonprovenanceframework.e2e.store.StoreDocuments;
import org.commonprovenanceframework.e2e.store.client.dto.StoredDocumentResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Reads non-repudiation evidence that comes as a signed token. The provenance processor serves the evidence
 * together with the component. The trusted party is asked separately for the copy it keeps, so that the two
 * can be compared.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwsNonRepudiationEvidenceReader implements NonRepudiationEvidenceReader {

    /**
     * The formats that a component may have been submitted in. The trusted party matches the format exactly,
     * and producers send it in upper case. So the reader tries both spellings before it decides that nothing
     * is kept.
     */
    private static final List<String> GRAPH_FORMATS = List.of("JSON", "json");

    private final StoreDocuments documents;
    private final TrustedPartyClient trustedParty;
    private final ControllerPlacements placements;
    private final EvidenceTokens tokens;

    @Override
    public Optional<ServedComponent> readComponent(String controllerId, String bundleId) {
        return documents.component(controllerId, bundleId).map(response -> served(bundleId, response));
    }

    @Override
    public Optional<ServedComponent> readTraversalInformation(String controllerId, String bundleId) {
        return documents.traversalInformation(controllerId, bundleId).map(response -> served(bundleId, response));
    }

    @Override
    public Optional<ServedComponent> readDomainSpecificPart(String controllerId, String bundleId) {
        return documents.domainSpecificPart(controllerId, bundleId).map(response -> served(bundleId, response));
    }

    @Override
    public Optional<byte[]> readRetainedComponent(String controllerId, String bundleId) {
        return retainedDocument(controllerId, bundleId)
                .map(TrustedPartyDocumentResponse::graph)
                .filter(graph -> !graph.isBlank())
                .map(graph -> decode(bundleId, graph));
    }

    @Override
    public List<NonRepudiationEvidence> readRetainedEvidence(String controllerId, String bundleId) {
        return retained(controllerId, bundleId, "evidence",
                        (trustedPartyUrl, format) -> trustedParty.getRetainedTokens(
                                trustedPartyUrl, controllerId, localPartOf(bundleId), format),
                        retained -> !retained.isEmpty())
                .map(retained -> retained.stream()
                        .map(token -> tokens.evidenceOf(bundleId, token.jwt()))
                        .filter(Objects::nonNull)
                        .toList())
                .orElse(List.of());
    }

    @Override
    public Optional<TrustedPartyIdentity> readTrustedPartyIdentity(String controllerId) {
        URI trustedPartyUrl = placements.organizationOf(controllerId).trustedPartyUrl();
        return Failures.quietly("Reading the identity of the trusted party", () -> trustedParty.getInfo(trustedPartyUrl))
                .map(TrustedPartyInfoResponse::id)
                .filter(id -> !id.isBlank())
                .map(TrustedPartyIdentity::new);
    }

    @Override
    public boolean holdsSigner(String controllerId) {
        URI trustedPartyUrl = placements.organizationOf(controllerId).trustedPartyUrl();
        return Failures.quietly(String.format("Reading the signer of '%s'", controllerId),
                        () -> trustedParty.getOrganization(trustedPartyUrl, controllerId))
                .map(RegisteredOrganizationResponse::clientCertificate)
                .filter(certificate -> !certificate.isBlank())
                .isPresent();
    }

    @Override
    public Optional<String> readBoundCertificateDigest(String controllerId, String bundleId) {
        return retainedDocument(controllerId, bundleId)
                .map(TrustedPartyDocumentResponse::certDigest)
                .filter(digest -> !digest.isBlank());
    }

    @Override
    public Optional<Boolean> reverifiesComponentSignature(String controllerId, String bundleId) {
        URI trustedPartyUrl = placements.organizationOf(controllerId).trustedPartyUrl();
        Optional<TrustedPartyDocumentResponse> retained = retainedDocument(controllerId, bundleId)
                .filter(document -> document.graph() != null && document.signature() != null);
        if (retained.isEmpty()) {
            return Optional.empty();
        }

        try {
            trustedParty.verifySignature(trustedPartyUrl, new SignatureVerificationRequest(
                    controllerId, retained.get().graph(), retained.get().signature()));
            return Optional.of(true);
        } catch (RuntimeException e) {
            log.debug("Trusted party rejected the signature it retains for '{}' of '{}': {}",
                    bundleId, controllerId, e.getMessage());
            return Optional.of(false);
        }
    }

    @Override
    public boolean verifiesOnItsOwn(NonRepudiationEvidence evidence) {
        return tokens.verifiesOnItsOwn(evidence);
    }

    @Override
    public Set<String> readKnownCertificateDigests(String controllerId) {
        URI trustedPartyUrl = placements.organizationOf(controllerId).trustedPartyUrl();
        return Failures.quietly(String.format("Reading the certificates of '%s'", controllerId),
                        () -> trustedParty.getOrganizationCertificates(trustedPartyUrl, controllerId))
                .<Set<String>>map(organization -> Stream.concat(
                                Stream.ofNullable(organization.clientCertificate()),
                                organization.revokedCertificates() == null
                                        ? Stream.<String>empty()
                                        : organization.revokedCertificates().stream())
                        .map(tokens::certificateDigestOf)
                        .flatMap(Optional::stream)
                        .collect(Collectors.toCollection(LinkedHashSet::new)))
                .orElse(Set.of());
    }

    @Override
    public Optional<CertificateValidity> validityOf(String certificate) {
        return tokens.validityOf(certificate);
    }

    @Override
    public Optional<String> digestOf(byte[] content, String hashAlgorithm) {
        return tokens.digestOf(content, hashAlgorithm);
    }

    private ServedComponent served(String bundleId, StoredDocumentResponse response) {
        return new ServedComponent(
                bundleId, decode(bundleId, response.graph()), tokens.evidenceOf(bundleId, response.jwt()));
    }

    private Optional<TrustedPartyDocumentResponse> retainedDocument(String controllerId, String bundleId) {
        return retained(controllerId, bundleId, "component",
                (trustedPartyUrl, format) -> trustedParty.getRetainedDocument(
                        trustedPartyUrl, controllerId, localPartOf(bundleId), format),
                document -> true);
    }

    private <T> Optional<T> retained(String controllerId, String bundleId, String what,
                                     BiFunction<URI, String, T> request, Predicate<T> found) {
        URI trustedPartyUrl = placements.organizationOf(controllerId).trustedPartyUrl();
        return GRAPH_FORMATS.stream()
                .map(format -> Failures.quietly(
                        String.format("Reading the retained %s '%s' of '%s' as %s", what, bundleId, controllerId, format),
                        () -> request.apply(trustedPartyUrl, format)))
                .flatMap(Optional::stream)
                .filter(found)
                .findFirst();
    }

    private byte[] decode(String bundleId, String encodedGraph) {
        try {
            return Base64.getDecoder().decode(encodedGraph);
        } catch (IllegalArgumentException e) {
            throw new UnverifiableEvidenceException(bundleId, "the component is not valid base64", e);
        }
    }

    /**
     * @return the local part of a component identifier. The trusted party finds components by this part,
     *         while the evidence names them by their full identifier.
     */
    private String localPartOf(String bundleId) {
        if (bundleId == null) {
            return null;
        }
        int separator = bundleId.lastIndexOf('/');
        return separator < 0 ? bundleId : bundleId.substring(separator + 1);
    }
}
