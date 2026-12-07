package org.commonprovenanceframework.e2e.support;

import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;

import java.time.Instant;

public final class NonRepudiationEvidenceBuilder {

    private String token = "evidence-token";
    private String issuer = "trusted-party";
    private String subject;
    private String controllerId;
    private String componentDigest = "component-digest";
    private String hashAlgorithm = "SHA-256";
    private String signingCertificate = "MIIBcertificate==";
    private Instant issuedAt;
    private Instant componentFinalizedAt;

    private NonRepudiationEvidenceBuilder() {
    }

    public static NonRepudiationEvidenceBuilder evidence() {
        return new NonRepudiationEvidenceBuilder();
    }

    public NonRepudiationEvidenceBuilder token(String token) {
        this.token = token;
        return this;
    }

    public NonRepudiationEvidenceBuilder issuer(String issuer) {
        this.issuer = issuer;
        return this;
    }

    public NonRepudiationEvidenceBuilder subject(String subject) {
        this.subject = subject;
        return this;
    }

    public NonRepudiationEvidenceBuilder controllerId(String controllerId) {
        this.controllerId = controllerId;
        return this;
    }

    public NonRepudiationEvidenceBuilder componentDigest(String componentDigest) {
        this.componentDigest = componentDigest;
        return this;
    }

    public NonRepudiationEvidenceBuilder signingCertificate(String signingCertificate) {
        this.signingCertificate = signingCertificate;
        return this;
    }

    public NonRepudiationEvidenceBuilder issuedAt(Instant issuedAt) {
        this.issuedAt = issuedAt;
        return this;
    }

    public NonRepudiationEvidenceBuilder componentFinalizedAt(Instant componentFinalizedAt) {
        this.componentFinalizedAt = componentFinalizedAt;
        return this;
    }

    public NonRepudiationEvidence build() {
        return new NonRepudiationEvidence(token, issuer, subject, controllerId, componentDigest, hashAlgorithm,
                signingCertificate, "http://trusted-party", issuedAt, componentFinalizedAt);
    }
}
