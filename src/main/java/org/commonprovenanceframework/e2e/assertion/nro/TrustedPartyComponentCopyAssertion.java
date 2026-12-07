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

import lombok.RequiredArgsConstructor;
import java.util.Optional;

/**
 * Checks that the trusted party keeps a copy of the component. The digest of that copy must match the digest
 * in the evidence served with the component.
 */
@ProvenanceAssertion("nro.trustedPartyComponentCopy")
@RequiredArgsConstructor
public class TrustedPartyComponentCopyAssertion implements Assertion<ComponentArguments> {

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
            case EvidenceLookup.Found found -> evaluate(found.binding(), found.component().evidence());
        };
    }

    private AssertionOutcome evaluate(ComponentBinding binding, NonRepudiationEvidence issued) {
        String expected = String.format("""
                the trusted party retaining a copy of '%s' that digests to the digest its evidence \
                attests""", binding.bundleId());
        Optional<byte[]> retained = evidence.readRetainedComponent(binding.controllerId(), binding.bundleId());
        if (retained.isEmpty()) {
            return AssertionOutcome.failed(expected, "the trusted party retains no copy of the component", """
                    The trusted party stores copies of the finalized provenance components it \
                    issues evidence for.""");
        }
        if (issued.componentDigest() == null || issued.componentDigest().isBlank()) {
            return AssertionOutcome.failed(expected, "evidence carrying no component digest", """
                    The evidence served with the component attests no digest, so the retained copy \
                    cannot be compared with it.""");
        }
        Optional<String> digest = evidence.digestOf(retained.get(), issued.hashAlgorithm());
        if (digest.isEmpty()) {
            return AssertionOutcome.failed(expected, """
                    a retained copy whose digest cannot be computed with the hash algorithm the \
                    evidence names""", """
                    The digest of the retained copy could not be computed, so it cannot be compared \
                    with the evidence.""");
        }
        if (!digest.get().equalsIgnoreCase(issued.componentDigest())) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("a retained copy digesting to %s", digest.get()),
                    String.format("""
                            The copy the trusted party retains is not the component it issued \
                            evidence for, which digests to %s.""", issued.componentDigest()));
        }
        return AssertionOutcome.passed(expected);
    }
}
