package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.SubmittedComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.SubmissionLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.UnreadableComponentException;
import org.commonprovenanceframework.e2e.store.model.GraphComparison;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

/**
 * Checks that the Store serves a version of a component as it was submitted. Identical bytes pass. The same
 * statements in a different serialization also pass.
 */
@ProvenanceAssertion("storage.servedAsSubmitted")
@RequiredArgsConstructor
public class ServedAsSubmittedAssertion implements Assertion<ServedAsSubmittedAssertion.Arguments> {

    public record Arguments(@NotBlank @ComponentId String component, @Positive int version) {
    }

    private final SubmittedComponentLookup submissions;
    private final ProvenanceStoreReader store;

    @Override
    public Class<Arguments> argumentType() {
        return Arguments.class;
    }

    @Override
    public AssertionOutcome assertThat(Arguments arguments, AssertionContext context) {
        String component = arguments.component();
        int version = arguments.version();
        Optional<ComponentBinding> bound = context.binding(component);
        if (bound.isEmpty()) {
            return StoredComponentLookup.missingBinding(component);
        }
        ComponentBinding binding = bound.get();
        int recorded = binding.versionIds().size();
        if (version > recorded) {
            return AssertionOutcome.failed(
                    String.format("version %d of component '%s' recorded by ingestion", version, component),
                    String.format("ingestion recorded %d version(s)", recorded),
                    String.format("Ingestion recorded %d version(s) of component '%s', so there is no version %d to compare.",
                            recorded, component, version));
        }
        String versionId = binding.versionIds().get(version - 1);
        return switch (submissions.version(component, versionId, context)) {
            case SubmissionLookup.Unavailable unavailable -> unavailable.outcome();
            case SubmissionLookup.Found found -> compare(component, version, versionId, binding.controllerId(), found.graph());
        };
    }

    private AssertionOutcome compare(String component, int version, String versionId, String controllerId, String graph) {
        String expected = String.format("version %d of component '%s' ('%s') is served as it was submitted",
                version, component, versionId);
        Optional<GraphComparison> compared;
        try {
            compared = store.compareWithServed(controllerId, versionId, graph);
        } catch (UnreadableComponentException e) {
            return AssertionOutcome.failed(expected,
                    String.format("the Store served a graph that cannot be read: %s", e.reason()),
                    String.format("""
                            The graph the Store served for version '%s' could not be read, \
                            so it was not compared with the submitted graph.""", versionId));
        }
        if (compared.isEmpty()) {
            return AssertionOutcome.failed(expected,
                    String.format("the Store served no component for '%s'", versionId),
                    String.format("The Store did not serve version '%s' of component '%s' of controller '%s'.",
                            versionId, component, controllerId));
        }
        GraphComparison comparison = compared.get();
        if (comparison.identicalBytes()) {
            return AssertionOutcome.passed(expected);
        }
        if (comparison.sameStatements()) {
            return AssertionOutcome.passed(
                    String.format("%s; the Store serves the same statements in a different serialization", expected));
        }
        return AssertionOutcome.failed(expected,
                String.format("statements only submitted: %s; statements only served: %s",
                        comparison.onlySubmitted(), comparison.onlyServed()),
                String.format("""
                        The Store serves version '%s' of component '%s' with statements that differ from \
                        the submitted graph. Values are compared as written, so a value written differently \
                        counts as changed.""", versionId, component));
    }
}
