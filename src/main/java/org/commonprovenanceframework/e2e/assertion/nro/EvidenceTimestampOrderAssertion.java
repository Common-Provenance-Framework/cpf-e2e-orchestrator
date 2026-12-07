package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import lombok.RequiredArgsConstructor;

import java.time.Duration;

/**
 * Checks that the evidence was not created before the component it covers was finalized. The two times come
 * from different machines. So a finalization time that is later than the evidence time by no more than the
 * configured clock difference is accepted.
 */
@ProvenanceAssertion("nro.evidenceTimestampOrder")
@RequiredArgsConstructor
public class EvidenceTimestampOrderAssertion implements Assertion<ComponentArguments> {

    private final NonRepudiationLookup lookup;
    private final EvidenceClockProperties properties;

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
        Duration tolerance = properties.clockTolerance();
        String expected = String.format("evidence for '%s' issued no earlier than %s before the component was finalized",
                binding.bundleId(), tolerance);
        NonRepudiationEvidence issued = served.evidence();
        if (issued.componentFinalizedAt() == null) {
            return AssertionOutcome.failed(expected, "evidence carrying no finalization timestamp",
                    """
                    The evidence carries no finalization timestamp, so the order of finalization and \
                    evidence generation cannot be judged.""");
        }
        if (issued.issuedAt() == null) {
            return AssertionOutcome.failed(expected, "evidence carrying no generation timestamp",
                    """
                    The evidence carries no generation timestamp, so the order of finalization and \
                    evidence generation cannot be judged.""");
        }
        Duration lead = Duration.between(issued.issuedAt(), issued.componentFinalizedAt());
        if (lead.compareTo(tolerance) > 0) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("a component finalized at %s, %s after the evidence was issued at %s",
                            issued.componentFinalizedAt(), lead, issued.issuedAt()),
                    """
                    Evidence cannot have been generated before the component it attests was finalized, \
                    and the difference is larger than the clock difference allowed between the two \
                    services.""");
        }
        return AssertionOutcome.passed(expected);
    }
}
