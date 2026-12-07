package org.commonprovenanceframework.e2e.nro;

import com.nimbusds.jose.JWSObject;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.ECDSAVerifier;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.util.Base64;
import org.commonprovenanceframework.e2e.common.Failures;
import org.commonprovenanceframework.e2e.nro.model.CertificateValidity;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.interfaces.ECPublicKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Component
@Slf4j
public class EvidenceTokens {

    private static final Map<String, String> DIGEST_ALGORITHMS = Map.of(
            "SHA256", "SHA-256",
            "SHA-256", "SHA-256",
            "SHA384", "SHA-384",
            "SHA-384", "SHA-384",
            "SHA512", "SHA-512",
            "SHA-512", "SHA-512");

    private static final String ISSUER = "iss";
    private static final String SUBJECT = "sub";
    private static final String CONTROLLER = "org_id";
    private static final String DIGEST = "doc_digest";
    private static final String HASH_ALGORITHM = "hash_alg";
    private static final String ISSUED_AT = "iat";
    private static final String FINALIZED_AT = "doc_iat";
    private static final String TRUSTED_PARTY_URI = "trustedPartyUri";

    /**
     * Reads evidence into the facts that the non-repudiation policy names. A claim that the evidence does not
     * have becomes a null field, because the checks decide if the evidence must have it.
     */
    public NonRepudiationEvidence evidenceOf(String bundleId, String token) {
        if (token == null || token.isBlank()) {
            return null;
        }

        try {
            JWSObject jws = JWSObject.parse(token);
            Map<String, Object> claims = jws.getPayload().toJSONObject();
            return new NonRepudiationEvidence(
                    token,
                    text(claims.get(ISSUER)),
                    text(claims.get(SUBJECT)),
                    text(claims.get(CONTROLLER)),
                    text(claims.get(DIGEST)),
                    text(claims.get(HASH_ALGORITHM)),
                    embeddedCertificateOf(jws),
                    text(jws.getHeader().getCustomParam(TRUSTED_PARTY_URI)),
                    instant(claims.get(ISSUED_AT)),
                    instant(claims.get(FINALIZED_AT)));
        } catch (Exception e) {
            throw new UnverifiableEvidenceException(bundleId, Failures.rootMessageOf(e), e);
        }
    }

    public boolean verifiesOnItsOwn(NonRepudiationEvidence evidence) {
        if (evidence == null || evidence.signingCertificate() == null) {
            return false;
        }
        return certificateOf(evidence.signingCertificate())
                .map(certificate -> verifies(evidence.token(), certificate.getPublicKey()))
                .orElse(false);
    }

    public Optional<CertificateValidity> validityOf(String certificate) {
        return certificateOf(certificate).map(parsed -> new CertificateValidity(
                parsed.getNotBefore().toInstant(), parsed.getNotAfter().toInstant()));
    }

    public Optional<String> digestOf(byte[] content, String hashAlgorithm) {
        if (content == null || hashAlgorithm == null) {
            return Optional.empty();
        }
        String algorithm = DIGEST_ALGORITHMS.get(hashAlgorithm.trim().toUpperCase(Locale.ROOT));
        if (algorithm == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(HexFormat.of().formatHex(MessageDigest.getInstance(algorithm).digest(content)));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public Optional<String> certificateDigestOf(String pem) {
        return certificateOf(pem).flatMap(certificate -> {
            try {
                return Optional.of(HexFormat.of().formatHex(
                        MessageDigest.getInstance("SHA-256").digest(certificate.getEncoded())));
            } catch (Exception e) {
                return Optional.empty();
            }
        });
    }

    private boolean verifies(String token, PublicKey key) {
        try {
            JWSObject jws = JWSObject.parse(token);
            JWSVerifier verifier = switch (key) {
                case ECPublicKey ec -> new ECDSAVerifier(ec);
                case RSAPublicKey rsa -> new RSASSAVerifier(rsa);
                default -> null;
            };
            return verifier != null && jws.verify(verifier);
        } catch (Exception e) {
            log.debug("Evidence did not verify against the certificate it carries: {}", e.getMessage());
            return false;
        }
    }

    /**
     * @return the certificate that the evidence carries, so it can be verified without fetching anything, or
     *         null when it carries none
     */
    private String embeddedCertificateOf(JWSObject jws) {
        List<Base64> chain = jws.getHeader().getX509CertChain();
        if (chain == null || chain.isEmpty()) {
            return null;
        }
        return String.format("""
                -----BEGIN CERTIFICATE-----
                %s
                -----END CERTIFICATE-----""", chain.getFirst().toString());
    }

    private Optional<X509Certificate> certificateOf(String pem) {
        if (pem == null || pem.isBlank()) {
            return Optional.empty();
        }
        try (ByteArrayInputStream stream = new ByteArrayInputStream(pem.getBytes(StandardCharsets.UTF_8))) {
            return Optional.of((X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(stream));
        } catch (Exception e) {
            log.debug("Certificate could not be read: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private String text(Object value) {
        return value == null ? null : value.toString();
    }

    private Instant instant(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return switch (value) {
                case Number seconds -> Instant.ofEpochSecond(seconds.longValue());
                default -> Instant.parse(value.toString());
            };
        } catch (RuntimeException e) {
            return null;
        }
    }
}
