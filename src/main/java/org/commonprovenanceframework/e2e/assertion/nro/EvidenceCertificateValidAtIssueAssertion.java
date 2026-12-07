package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.commonprovenanceframework.e2e.nro.model.CertificateValidity;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;

import lombok.RequiredArgsConstructor;
import java.time.Instant;
import java.util.Optional;

/**
 * Checks that the certificate in the evidence was valid at the time of issue that the evidence names. The
 * check fails when the evidence names no time of issue, or when the validity of its certificate cannot be
 * read.
 */
@ProvenanceAssertion("nro.evidenceCertificateValidAtIssue")
@RequiredArgsConstructor
public class EvidenceCertificateValidAtIssueAssertion implements Assertion<ComponentArguments> {

    private final NonRepudiationLookup lookup;
    private final NonRepudiationEvidenceReader evidence;

    @Override
    public Class<ComponentArguments> argumentType() {
        return ComponentArguments.class;
    }

    @Override
    public AssertionOutcome assertThat(ComponentArguments arguments, AssertionContext context) {
        return switch (lookup.evidence(arguments.component(), context)) {
            case EvidenceLookup.Unavailable unavailable -> unavailable.outcome();
            case EvidenceLookup.Found found -> evaluate(found.binding(), found.component());
        };
    }

    private AssertionOutcome evaluate(ComponentBinding binding, ServedComponent served) {
        String expected = String.format(
                "evidence for '%s' issued while the certificate signing it was valid", binding.bundleId());
        NonRepudiationEvidence issued = served.evidence();
        Instant issuedAt = issued.issuedAt();
        if (issuedAt == null) {
            return AssertionOutcome.failed(expected, "evidence naming no time of issue",
                    """
                    The evidence names no time of issue, so it cannot be established that the \
                    certificate signing it was valid then.""");
        }

        Optional<CertificateValidity> validity = evidence.validityOf(issued.signingCertificate());
        if (validity.isEmpty()) {
            return AssertionOutcome.failed(expected, "evidence whose signing certificate cannot be read",
                    """
                    The certificate the evidence carries cannot be read, so it cannot be established \
                    that it was valid when the evidence was issued.""");
        }

        CertificateValidity period = validity.get();
        if (!period.covers(issuedAt)) {
            return AssertionOutcome.failed(expected,
                    String.format("evidence issued at %s outside the certificate validity of %s to %s",
                            issuedAt, period.notBefore(), period.notAfter()),
                    """
                    Evidence must remain verifiable in the long term, which requires the \
                    certificate signing it to have been valid when the evidence was issued.""");
        }
        return AssertionOutcome.passed(expected);
    }
}
