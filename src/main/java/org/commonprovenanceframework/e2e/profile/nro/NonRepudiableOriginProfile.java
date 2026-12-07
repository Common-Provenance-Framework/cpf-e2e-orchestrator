package org.commonprovenanceframework.e2e.profile.nro;

import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.profile.AssertionProfile;
import org.commonprovenanceframework.e2e.profile.ChainUnderTest;
import org.commonprovenanceframework.e2e.profile.ExpectationFactory;
import org.commonprovenanceframework.e2e.profile.ProvenanceAssertionProfile;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;

import lombok.RequiredArgsConstructor;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks that the origin of every component cannot be denied. The evidence of each component verifies with a
 * declared trust anchor, names the trusted party and the component, and was issued while its certificate was
 * valid. Its timestamps are in an order that the clock tolerance can explain. The trusted party holds the
 * certificate of the controller and keeps a copy of the component whose signature still verifies. It also
 * keeps the evidence obtained for the component and for its views. The traversal information and the
 * domain-specific part get their own evidence. The evidence served with every recorded version of a component
 * verifies and matches that version.
 */
@ProvenanceAssertionProfile("nro-required")
@RequiredArgsConstructor
public class NonRepudiableOriginProfile implements AssertionProfile {

    private static final String EVIDENCE_AUTHENTICITY = "nro.evidenceAuthenticity";
    private static final String EVIDENCE_CERTIFICATE_VALID_AT_ISSUE = "nro.evidenceCertificateValidAtIssue";
    private static final String EVIDENCE_ISSUER = "nro.evidenceIssuer";
    private static final String EVIDENCE_SUBJECT = "nro.evidenceSubject";
    private static final String EVIDENCE_TIMESTAMP_ORDER = "nro.evidenceTimestampOrder";
    private static final String SIGNING_CERTIFICATE_REGISTERED = "nro.signingCertificateRegistered";
    private static final String VIEW_EVIDENCE = "nro.viewEvidence";
    private static final String TRUSTED_PARTY_COMPONENT_COPY = "nro.trustedPartyComponentCopy";
    private static final String TRUSTED_PARTY_EVIDENCE_RETENTION = "nro.trustedPartyEvidenceRetention";
    private static final String RETAINED_SIGNATURE_VERIFIES = "nro.retainedSignatureVerifies";
    private static final String VERSION_EVIDENCE = "nro.versionEvidence";

    private static final List<String> PER_COMPONENT = List.of(
            EVIDENCE_AUTHENTICITY,
            EVIDENCE_CERTIFICATE_VALID_AT_ISSUE,
            EVIDENCE_ISSUER,
            EVIDENCE_SUBJECT,
            EVIDENCE_TIMESTAMP_ORDER,
            SIGNING_CERTIFICATE_REGISTERED,
            VIEW_EVIDENCE,
            TRUSTED_PARTY_COMPONENT_COPY,
            TRUSTED_PARTY_EVIDENCE_RETENTION,
            RETAINED_SIGNATURE_VERIFIES,
            VERSION_EVIDENCE);

    private final ExpectationFactory expectations;

    @Override
    public List<ExpectationSpec> expectationsFor(ChainUnderTest chain) {
        List<ExpectationSpec> expected = new ArrayList<>();
        for (String component : chain.components()) {
            for (String type : PER_COMPONENT) {
                expected.add(expectations.of(type, component, new ComponentArguments(component)));
            }
        }

        return expected;
    }
}
