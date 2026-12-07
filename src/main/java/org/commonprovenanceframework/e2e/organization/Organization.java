package org.commonprovenanceframework.e2e.organization;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.net.URI;
import java.util.List;

public record Organization(
        @NotBlank String id,
        @NotNull URI storeUrl,
        @NotNull URI trustedPartyUrl,
        List<String> trustedPartyCertificates
) {

    public Organization {
        trustedPartyCertificates = trustedPartyCertificates == null
                ? List.of()
                : trustedPartyCertificates.stream()
                        .filter(certificate -> certificate != null && !certificate.isBlank())
                        .toList();
    }
}
