package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.SubmissionLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.UnreadableComponentException;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class SubmittedComponentLookup {

    private final ProvenanceStoreReader store;

    public SubmissionLookup version(String component, String versionId, AssertionContext context) {
        Optional<ComponentBinding> found = context.binding(component);
        if (found.isEmpty()) {
            return new SubmissionLookup.Unavailable(StoredComponentLookup.missingBinding(component));
        }
        ComponentBinding binding = found.get();
        if (binding.submissions().get(versionId) == null) {
            return new SubmissionLookup.Unavailable(AssertionOutcome.failed(
                    String.format("the submission recorded for version '%s' of component '%s'", versionId, component),
                    "no submission was recorded",
                    String.format("No submission was recorded for version '%s'.", versionId)));
        }
        String graph = binding.submissions().get(versionId).graph();
        if (graph == null || graph.isBlank()) {
            return new SubmissionLookup.Unavailable(AssertionOutcome.failed(
                    String.format("the graph submitted for version '%s'", versionId),
                    "the recorded submission holds no graph",
                    String.format("The submission recorded for version '%s' holds no graph.", versionId)));
        }
        StoredComponent parsed;
        try {
            parsed = store.parseComponent(versionId, graph);
        } catch (UnreadableComponentException e) {
            return new SubmissionLookup.Unavailable(AssertionOutcome.failed(
                    String.format("a readable graph submitted for version '%s'", versionId),
                    String.format("a submitted graph that cannot be parsed: %s", e.reason()),
                    String.format("The graph recorded as submitted for version '%s' could not be parsed.", versionId)));
        }
        return new SubmissionLookup.Found(binding, versionId, graph, parsed);
    }

    /**
     * Reads the submission recorded for a version, like {@link #version}. It also requires the submitted
     * graph to declare the identifier that the component was submitted under. It returns a found submission
     * only when the parsed graph declares a bundle identifier that is not blank. It returns every failure of
     * {@link #version} unchanged. A graph that declares no identifier fails with the same texts for every
     * caller. The purpose is the phrase at the end of the reason. It says what the identifier was needed for.
     */
    public SubmissionLookup identifiedVersion(String component, String versionId, String purpose,
            AssertionContext context) {
        SubmissionLookup lookup = version(component, versionId, context);
        if (lookup instanceof SubmissionLookup.Found found
                && (found.component().bundleUri() == null || found.component().bundleUri().isBlank())) {
            return new SubmissionLookup.Unavailable(AssertionOutcome.failed(
                    String.format("the component identifier declared by the graph submitted for '%s'", versionId),
                    "a submitted graph declaring no bundle identifier",
                    String.format("The graph recorded as submitted for '%s' declares no bundle identifier to %s.",
                            versionId, purpose)));
        }
        return lookup;
    }
}
