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

import lombok.RequiredArgsConstructor;
import java.util.Optional;

/**
 * Checks that the traversal information and the domain-specific part of a component each come with their own
 * evidence. That evidence must cover the part it comes with, and it must not be the evidence of the whole
 * component. The check fails when the whole component comes without evidence.
 */
@ProvenanceAssertion("nro.viewEvidence")
@RequiredArgsConstructor
public class ViewEvidenceAssertion implements Assertion<ComponentArguments> {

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
            case EvidenceLookup.Found whole -> views(arguments, context, whole.component().evidence());
        };
    }

    private AssertionOutcome views(ComponentArguments arguments, AssertionContext context, NonRepudiationEvidence whole) {
        AssertionOutcome traversal = subset(
                lookup.traversalInformation(arguments.component(), context), "the traversal information", whole);
        if (!(traversal instanceof AssertionOutcome.Passed)) {
            return traversal;
        }
        AssertionOutcome domain = subset(
                lookup.domainSpecific(arguments.component(), context), "the domain-specific part", whole);
        if (!(domain instanceof AssertionOutcome.Passed)) {
            return domain;
        }
        return AssertionOutcome.passed(String.format("""
                evidence issued for the traversal information and the domain-specific part of component \
                '%s'""", arguments.component()));
    }

    private AssertionOutcome subset(EvidenceLookup lookup, String granularity, NonRepudiationEvidence whole) {
        return switch (lookup) {
            case EvidenceLookup.Unavailable unavailable -> unavailable.outcome();
            case EvidenceLookup.Found found -> evaluate(found.binding(), found.component(), granularity, whole);
        };
    }

    private AssertionOutcome evaluate(
            ComponentBinding binding,
            ServedComponent served,
            String granularity,
            NonRepudiationEvidence whole
    ) {
        String expected = String.format("evidence issued for %s of '%s'", granularity, binding.bundleId());
        if (!served.hasEvidence()) {
            return AssertionOutcome.failed(expected, String.format("%s was served without evidence", granularity),
                    """
                    When only a subset of a component is served, new non-repudiation evidence must be \
                    issued for that subset, otherwise the parts of a chain that can be disclosed \
                    cannot be authenticated on their own.""");
        }

        NonRepudiationEvidence issued = served.evidence();
        if (issued.componentDigest() == null || issued.hashAlgorithm() == null) {
            return AssertionOutcome.failed(expected, "evidence that attests no digest of the subset",
                    "Evidence issued for a subset must attest that subset's content.");
        }

        Optional<String> recomputed = evidence.digestOf(served.content(), issued.hashAlgorithm());
        if (recomputed.isPresent() && !recomputed.get().equalsIgnoreCase(issued.componentDigest())) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("""
                            evidence attesting digest %s for a subset that digests to %s""",
                            issued.componentDigest(), recomputed.get()),
                    String.format("""
                            The evidence served with %s attests different content, so it is the evidence \
                            for the whole component rather than for the subset served.""", granularity));
        }
        return distinctFromWholeComponent(expected, issued, whole, granularity);
    }

    /**
     * A part must carry evidence created for that part, not the evidence of the whole component. Evidence for
     * the whole component says nothing about one part of it. This is the reason to create evidence for a part
     * at all.
     */
    private AssertionOutcome distinctFromWholeComponent(
            String expected,
            NonRepudiationEvidence subset,
            NonRepudiationEvidence whole,
            String granularity
    ) {
        if (subset.token().equals(whole.token())) {
            return AssertionOutcome.failed(expected,
                    "the evidence issued for the whole component, served again for the subset",
                    String.format("""
                            No new evidence was issued for %s; the evidence served with it is the \
                            evidence for the whole component, which attests the content that was withheld \
                            as much as the content that was served.""", granularity));
        }
        return AssertionOutcome.passed(expected);
    }
}
