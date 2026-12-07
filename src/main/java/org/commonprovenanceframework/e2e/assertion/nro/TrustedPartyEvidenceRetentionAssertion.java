package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.Pause;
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
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks that the trusted party keeps every piece of evidence obtained for the component and for each of its
 * views served with evidence. The check reads the kept evidence only after it has requested the component and
 * both views, because requesting a view can create new evidence. It reads the list again every half second
 * until it holds every piece or the configured time window has passed.
 */
@ProvenanceAssertion("nro.trustedPartyEvidenceRetention")
@RequiredArgsConstructor
public class TrustedPartyEvidenceRetentionAssertion implements Assertion<ComponentArguments> {

    private static final Duration READ_INTERVAL = Duration.ofMillis(500);

    private final NonRepudiationLookup lookup;
    private final NonRepudiationEvidenceReader evidence;
    private final EvidenceRetentionProperties properties;
    private final Pause pause;

    @Override
    public Class<ComponentArguments> argumentType() {
        return ComponentArguments.class;
    }

    @Override
    public AssertionOutcome assertThat(ComponentArguments arguments, AssertionContext context) {
        String component = arguments.component();
        return switch (lookup.evidence(component, context)) {
            case EvidenceLookup.Unavailable unavailable -> unavailable.outcome();
            case EvidenceLookup.Found whole -> switch (lookup.traversalInformation(component, context)) {
                case EvidenceLookup.Unavailable unavailable -> unavailable.outcome();
                case EvidenceLookup.Found traversal -> switch (lookup.domainSpecific(component, context)) {
                    case EvidenceLookup.Unavailable unavailable -> unavailable.outcome();
                    case EvidenceLookup.Found domain ->
                            evaluate(whole.binding(), whole.component(), traversal.component(), domain.component());
                };
            };
        };
    }

    private AssertionOutcome evaluate(ComponentBinding binding, ServedComponent whole,
                                      ServedComponent traversal, ServedComponent domain) {
        Map<String, NonRepudiationEvidence> obtained = new LinkedHashMap<>();
        obtained.put("the component", whole.evidence());
        if (traversal.hasEvidence()) {
            obtained.put("the traversal information", traversal.evidence());
        }
        if (domain.hasEvidence()) {
            obtained.put("the domain-specific part", domain.evidence());
        }
        String expected = String.format("the trusted party retaining the evidence obtained for '%s': %s",
                binding.bundleId(), String.join(", ", obtained.keySet()));

        List<String> unretained = unretained(obtained, binding);
        Duration waited = Duration.ZERO;
        while (!unretained.isEmpty() && waited.plus(READ_INTERVAL).compareTo(properties.retentionWindow()) <= 0) {
            pause.pause(READ_INTERVAL);
            waited = waited.plus(READ_INTERVAL);
            unretained = unretained(obtained, binding);
        }
        if (!unretained.isEmpty()) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("no retained evidence for %s", String.join(" and ", unretained)),
                    """
                    The trusted party stores all evidence issued for a component, including the \
                    evidence issued for a subset of it.""");
        }
        return AssertionOutcome.passed(expected);
    }

    private List<String> unretained(Map<String, NonRepudiationEvidence> obtained, ComponentBinding binding) {
        List<NonRepudiationEvidence> kept = evidence.readRetainedEvidence(binding.controllerId(), binding.bundleId());
        return obtained.entrySet().stream()
                .filter(part -> kept.stream().noneMatch(copy -> agrees(copy, part.getValue())))
                .map(Map.Entry::getKey)
                .toList();
    }

    private boolean agrees(NonRepudiationEvidence retained, NonRepudiationEvidence issued) {
        if (retained.token().equals(issued.token())) {
            return true;
        }
        return retained.componentDigest() != null
                && retained.componentDigest().equalsIgnoreCase(issued.componentDigest())
                && retained.subject() != null
                && retained.subject().equals(issued.subject());
    }
}
