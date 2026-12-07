package org.commonprovenanceframework.e2e.nro.model;

/**
 * The identity that a trusted party publishes for itself. The issuer named in evidence is compared with it.
 *
 * @param id the trusted party identifier
 */
public record TrustedPartyIdentity(
        String id
) {
}
