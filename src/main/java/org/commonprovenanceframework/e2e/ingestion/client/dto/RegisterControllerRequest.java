package org.commonprovenanceframework.e2e.ingestion.client.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * The registration of a controller with org-sim. Without a {@code clientCertificate}, org-sim issues a
 * certificate for the controller. With one, the request also carries {@code clientKey} and the
 * {@code intermediateCertificates} that chain it.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RegisterControllerRequest(
        String organizationId,
        String storageBaseUrl,
        List<String> intermediateCertificates,
        String clientCertificate,
        String clientKey
) {
}
