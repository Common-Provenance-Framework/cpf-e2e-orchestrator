package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.commonprovenanceframework.e2e.nro.UnverifiableEvidenceException;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.BiFunction;

/**
 * Reads a scenario component and its evidence from the provenance processor. All non-repudiation checks use
 * it, so a component that cannot be read is reported the same way everywhere. A check that asks for the
 * evidence of a component expects the evidence to come with the component. So the check fails when the
 * component comes without evidence, or when ingestion recorded no identifiers for it.
 */
@Component
@RequiredArgsConstructor
public class NonRepudiationLookup {

    private final NonRepudiationEvidenceReader evidence;

    public EvidenceLookup lookup(String component, AssertionContext context) {
        return lookup(component, context, "the component", evidence::readComponent);
    }

    public EvidenceLookup evidence(String component, AssertionContext context) {
        return switch (lookup(component, context)) {
            case EvidenceLookup.Unavailable unavailable -> unavailable;
            case EvidenceLookup.Found found when !found.component().hasEvidence() ->
                    new EvidenceLookup.Unavailable(AssertionOutcome.failed(
                            String.format("non-repudiation evidence served with component '%s'",
                                    found.binding().bundleId()),
                            "the component was served without evidence",
                            String.format("Component '%s' was served without non-repudiation evidence.",
                                    found.binding().bundleId())));
            case EvidenceLookup.Found found -> found;
        };
    }

    public EvidenceLookup traversalInformation(String component, AssertionContext context) {
        return lookup(component, context, "the traversal information", evidence::readTraversalInformation);
    }

    public EvidenceLookup domainSpecific(String component, AssertionContext context) {
        return lookup(component, context, "the domain-specific part", evidence::readDomainSpecificPart);
    }

    private EvidenceLookup lookup(
            String component,
            AssertionContext context,
            String granularity,
            BiFunction<String, String, Optional<ServedComponent>> retrieval
    ) {
        Optional<ComponentBinding> binding = context.binding(component);
        if (binding.isEmpty()) {
            return new EvidenceLookup.Unavailable(AssertionOutcome.failed(
                    String.format("identifiers recorded by ingestion for component '%s'", component),
                    "ingestion recorded none",
                    String.format("""
                            Ingestion finished without recording the identifiers of component '%s', \
                            so nothing could be read for it.""", component)));
        }

        ComponentBinding finalized = binding.get();
        Optional<ServedComponent> served;
        try {
            served = retrieval.apply(finalized.controllerId(), finalized.bundleId());
        } catch (UnverifiableEvidenceException e) {
            return new EvidenceLookup.Unavailable(AssertionOutcome.failed(
                    String.format("readable evidence for '%s'", finalized.bundleId()),
                    "evidence that cannot be read",
                    e.getMessage()));
        }

        if (served.isEmpty()) {
            return new EvidenceLookup.Unavailable(AssertionOutcome.failed(
                    String.format("%s of '%s'", granularity, finalized.bundleId()),
                    "nothing was served",
                    String.format(
                            "The provenance processor did not serve %s of component '%s'.",
                            granularity, finalized.bundleId())));
        }
        return new EvidenceLookup.Found(finalized, served.get());
    }
}
