package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.SubmittedComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.assertion.model.SubmissionLookup;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import lombok.RequiredArgsConstructor;

/**
 * Checks that the evidence names the identifier that the component was submitted under. This identifier also
 * identifies the provenance controller that finalized the component. If the evidence also names a controller,
 * it must be the controller that finalized the component.
 */
@ProvenanceAssertion("nro.evidenceSubject")
@RequiredArgsConstructor
public class EvidenceSubjectAssertion implements Assertion<ComponentArguments> {

    private final NonRepudiationLookup lookup;
    private final SubmittedComponentLookup submissions;

    @Override
    public Class<ComponentArguments> argumentType() {
        return ComponentArguments.class;
    }

    @Override
    public AssertionOutcome assertThat(ComponentArguments arguments, AssertionContext context) {
        return switch (lookup.evidence(arguments.component(), context)) {
            case EvidenceLookup.Unavailable unavailable -> unavailable.outcome();
            case EvidenceLookup.Found found ->
                    switch (submissions.identifiedVersion(arguments.component(), found.binding().bundleId(),
                            "compare the evidence with", context)) {
                case SubmissionLookup.Unavailable unavailable -> unavailable.outcome();
                case SubmissionLookup.Found submitted ->
                        evaluate(found.binding(), found.component(), submitted.component().bundleUri());
            };
        };
    }

    private AssertionOutcome evaluate(ComponentBinding binding, ServedComponent served, String identifier) {
        String expected = String.format(
                "evidence naming component '%s' and, if it names a controller, controller '%s'",
                identifier, binding.controllerId());
        NonRepudiationEvidence issued = served.evidence();

        if (issued.subject() == null || issued.subject().isBlank()) {
            return AssertionOutcome.failed(expected, "evidence naming no component",
                    """
                    Evidence that names no component cannot make that component's origin \
                    non-repudiable.""");
        }
        if (!issued.subject().equals(identifier)) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("evidence naming component '%s'", issued.subject()),
                    """
                    The evidence was issued for a different component than the one that was submitted.""");
        }

        String claim = issued.controllerId();
        if (claim != null && !claim.isBlank() && !claim.equals(binding.controllerId())) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("evidence naming controller '%s'", claim),
                    """
                    The evidence attributes the component to a controller other than the one that \
                    finalized it, so it does not establish that component's origin.""");
        }
        return AssertionOutcome.passed(expected);
    }
}
