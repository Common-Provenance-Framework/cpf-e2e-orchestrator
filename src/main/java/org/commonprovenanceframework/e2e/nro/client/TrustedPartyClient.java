package org.commonprovenanceframework.e2e.nro.client;

import org.commonprovenanceframework.e2e.nro.client.dto.EvidenceTokenResponse;
import org.commonprovenanceframework.e2e.nro.client.dto.RegisteredOrganizationResponse;
import org.commonprovenanceframework.e2e.nro.client.dto.SignatureVerificationRequest;
import org.commonprovenanceframework.e2e.nro.client.dto.TrustedPartyDocumentResponse;
import org.commonprovenanceframework.e2e.nro.client.dto.TrustedPartyInfoResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.net.URI;
import java.util.List;

/**
 * Reads non-repudiation evidence from the trusted party, which is part of the system under test. The client
 * asks the trusted party directly, so that the evidence it keeps can be compared with the copy that the
 * provenance processor serves. The non-repudiation policy requires this separate storage of evidence. Every
 * call names the trusted party it goes to, so the client's own URL is never used.
 */
@FeignClient(name = "trustedParty", url = "http://trusted-party.invalid")
public interface TrustedPartyClient {

    /**
     * Reads the identity that the trusted party publishes for itself.
     *
     * @param trustedParty the trusted party to ask
     * @return the trusted party identifier
     */
    @GetMapping("/api/v1/info")
    TrustedPartyInfoResponse getInfo(URI trustedParty);

    /**
     * Reads the certificate that the trusted party holds for a provenance controller.
     *
     * @param trustedParty   the trusted party to ask
     * @param organizationId the provenance controller
     * @return the registered client certificate
     */
    @GetMapping("/api/v1/organizations/{organizationId}")
    RegisteredOrganizationResponse getOrganization(URI trustedParty, @PathVariable String organizationId);

    /**
     * Reads every certificate that the trusted party holds for a provenance controller, including the revoked
     * ones.
     *
     * @param trustedParty   the trusted party to ask
     * @param organizationId the provenance controller
     * @return the active certificate and the revoked ones
     */
    @GetMapping("/api/v1/organizations/{organizationId}/certs")
    RegisteredOrganizationResponse getOrganizationCertificates(
            URI trustedParty,
            @PathVariable String organizationId
    );

    /**
     * Reads the evidence that the trusted party keeps for a component.
     *
     * @param trustedParty   the trusted party to ask
     * @param organizationId the provenance controller that finalized the component
     * @param documentId     the local part of the component identifier
     * @param graphFormat    the format that the component was submitted in
     * @return every token created for that component, empty when none is kept
     */
    @GetMapping("/api/v1/organizations/{organizationId}/tokens/{documentId}/{graphFormat}")
    List<EvidenceTokenResponse> getRetainedTokens(
            URI trustedParty,
            @PathVariable String organizationId,
            @PathVariable String documentId,
            @PathVariable String graphFormat
    );

    /**
     * Reads the copy of a component that the trusted party keeps in case of a dispute.
     *
     * @param trustedParty   the trusted party to ask
     * @param organizationId the provenance controller that finalized the component
     * @param documentId     the local part of the component identifier
     * @param graphFormat    the format that the component was submitted in
     * @return the kept component, its signature and the certificate it is bound to
     */
    @GetMapping("/api/v1/organizations/{organizationId}/documents/{documentId}/{graphFormat}")
    TrustedPartyDocumentResponse getRetainedDocument(
            URI trustedParty,
            @PathVariable String organizationId,
            @PathVariable String documentId,
            @PathVariable String graphFormat
    );

    /**
     * Asks the trusted party to verify the signature of a component.
     *
     * @param trustedParty the trusted party to ask
     * @param request      the component and the signature to check
     */
    @PostMapping("/api/v1/verifySignature")
    void verifySignature(URI trustedParty, @RequestBody SignatureVerificationRequest request);
}
