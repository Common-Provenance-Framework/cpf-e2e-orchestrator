package org.commonprovenanceframework.e2e.nro;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSObject;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EvidenceTokensTest {

    private final EvidenceTokens tokens = new EvidenceTokens();

    @Test
    void evidenceOf_signedToken_readsItsClaims() throws Exception {
        JWSObject jws = new JWSObject(new JWSHeader.Builder(JWSAlgorithm.ES256).build(), new Payload(Map.of(
                "iss", "trusted-party-1",
                "sub", "http://store/ns/solo-head-1a2b",
                "doc_digest", "component-digest",
                "hash_alg", "SHA256",
                "iat", 1780000000)));
        jws.sign(new ECDSASigner(new ECKeyGenerator(Curve.P_256).generate()));

        NonRepudiationEvidence evidence = tokens.evidenceOf("solo-head-1a2b", jws.serialize());

        assertThat(evidence)
                .extracting(NonRepudiationEvidence::issuer, NonRepudiationEvidence::subject,
                        NonRepudiationEvidence::componentDigest, NonRepudiationEvidence::hashAlgorithm,
                        NonRepudiationEvidence::issuedAt)
                .containsExactly("trusted-party-1", "http://store/ns/solo-head-1a2b", "component-digest", "SHA256",
                        Instant.ofEpochSecond(1780000000));
    }

    @Test
    void evidenceOf_textThatIsNotAToken_throwsUnverifiableEvidence() {
        assertThatThrownBy(() -> tokens.evidenceOf("solo-head-1a2b", "not a token"))
                .isInstanceOf(UnverifiableEvidenceException.class);
    }

    @Test
    void digestOf_sha256_returnsTheHexDigest() {
        Optional<String> digest = tokens.digestOf("abc".getBytes(StandardCharsets.UTF_8), "SHA-256");

        assertThat(digest).contains("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void digestOf_unknownAlgorithm_returnsEmpty() {
        Optional<String> digest = tokens.digestOf("abc".getBytes(StandardCharsets.UTF_8), "MD5");

        assertThat(digest).isEmpty();
    }
}
