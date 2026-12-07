package org.commonprovenanceframework.e2e.nro.model;

import java.time.Instant;

/**
 * Non-repudiation evidence that a trusted party created for one finalized provenance component. It holds the
 * facts that the non-repudiation policy names, so checks never deal with the token format. Every field except
 * {@code token} is null when the evidence does not have it. Several checks are about exactly that.
 *
 * @param token                the evidence exactly as it was served, used to compare copies
 * @param issuer               the trusted party that created the evidence
 * @param subject              the component that the evidence was created for
 * @param controllerId         the provenance controller that the evidence was created for
 * @param componentDigest      the digest of the component, as the evidence states it
 * @param hashAlgorithm        the algorithm used to compute the digest
 * @param signingCertificate   the certificate that the evidence carries to verify itself
 * @param trustedPartyUri      where the trusted party that created the evidence can be reached
 * @param issuedAt             when the evidence was created
 * @param componentFinalizedAt when the component was finalized
 */
public record NonRepudiationEvidence(
        String token,
        String issuer,
        String subject,
        String controllerId,
        String componentDigest,
        String hashAlgorithm,
        String signingCertificate,
        String trustedPartyUri,
        Instant issuedAt,
        Instant componentFinalizedAt
) {
}
