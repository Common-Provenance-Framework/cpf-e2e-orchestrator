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
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.commonprovenanceframework.e2e.nro.model.TrustedPartyIdentity;

import lombok.RequiredArgsConstructor;
import java.util.Optional;

/**
 * Checks that the evidence names the trusted party that issued it, that this is the trusted party of the
 * deployment, and that the evidence carries its URI. The check fails when the trusted party does not serve
 * its identity.
 */
@ProvenanceAssertion("nro.evidenceIssuer")
@RequiredArgsConstructor
public class EvidenceIssuerAssertion implements Assertion<ComponentArguments> {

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
                "evidence for '%s' naming the trusted party that issued it", binding.bundleId());
        NonRepudiationEvidence issued = served.evidence();
        if (issued.issuer() == null || issued.issuer().isBlank()) {
            return AssertionOutcome.failed(expected, "evidence naming no issuer",
                    """
                    Evidence is associated with a trusted party by carrying that party's identifier, \
                    so evidence without one cannot be attributed.""");
        }

        Optional<TrustedPartyIdentity> identity = evidence.readTrustedPartyIdentity(binding.controllerId());
        if (identity.isEmpty()) {
            return AssertionOutcome.failed(expected, "the trusted party served no identity",
                    """
                    The issuer the evidence names is compared with the identity the trusted party \
                    serves, and it served none.""");
        }
        if (!issued.issuer().equals(identity.get().id())) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("evidence naming issuer '%s'", issued.issuer()),
                    String.format("""
                            The evidence names an issuer other than the trusted party at '%s', so it \
                            was not issued by the party under test.""", identity.get().id()));
        }
        if (issued.trustedPartyUri() == null || issued.trustedPartyUri().isBlank()) {
            return AssertionOutcome.failed(expected, "evidence naming no trusted party location",
                    "Evidence must carry everything needed to reach the party that issued it.");
        }
        return AssertionOutcome.passed(expected);
    }
}
