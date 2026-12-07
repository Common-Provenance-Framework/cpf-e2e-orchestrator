package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.SubmittedComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.SubmissionLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.UnreadableComponentException;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;

import lombok.RequiredArgsConstructor;
import java.util.Optional;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import jakarta.validation.constraints.NotBlank;

/**
 * Checks that the Store serves every finalized component as a single bundle. The bundle must have the full
 * identifier that the submitted graph declares.
 */
@ProvenanceAssertion("storage.componentAvailable")
@RequiredArgsConstructor
public class ComponentAvailableAssertion implements Assertion<ComponentAvailableAssertion.Arguments> {

    public record Arguments(@NotBlank @ComponentId String component) {
    }

    private final SubmittedComponentLookup submissions;
    private final ProvenanceStoreReader store;

    @Override
    public Class<Arguments> argumentType() {
        return Arguments.class;
    }

    @Override
    public AssertionOutcome assertThat(Arguments arguments, AssertionContext context) {
        Optional<ComponentBinding> binding = context.binding(arguments.component());
        if (binding.isEmpty()) {
            return StoredComponentLookup.missingBinding(arguments.component());
        }

        ComponentBinding component = binding.get();
        return switch (submissions.identifiedVersion(arguments.component(), component.bundleId(),
                "compare the served component with", context)) {
            case SubmissionLookup.Unavailable unavailable -> unavailable.outcome();
            case SubmissionLookup.Found submission -> served(component, submission.component().bundleUri());
        };
    }

    private AssertionOutcome served(ComponentBinding component, String submittedIdentifier) {
        String expected = String.format(
                "component '%s' is served by the store as a single bundle identified as '%s'",
                component.bundleId(), submittedIdentifier);
        try {
            return store.readComponent(component.controllerId(), component.bundleId())
                    .map(stored -> identified(stored, component, submittedIdentifier, expected))
                    .orElseGet(() -> AssertionOutcome.failed(
                            expected,
                            "no component was served",
                            String.format(
                                    "The store did not serve component '%s' of controller '%s'.",
                                    component.bundleId(), component.controllerId())));
        } catch (UnreadableComponentException e) {
            return AssertionOutcome.failed(expected, "a document that cannot be read", e.getMessage());
        }
    }

    private static AssertionOutcome identified(StoredComponent stored, ComponentBinding component,
                                               String submittedIdentifier, String expected) {
        if (stored.bundleUri() == null) {
            return AssertionOutcome.failed(
                    expected,
                    "a bundle declaring no identifier",
                    String.format("""
                            The store served component '%s' of controller '%s' \
                            as a bundle declaring no identifier.""",
                            component.bundleId(), component.controllerId()));
        }
        if (!stored.bundleUri().equals(submittedIdentifier)) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("a bundle identified as '%s'", stored.bundleUri()),
                    String.format("""
                            The store served component '%s' of controller '%s' \
                            as a bundle with another identifier.""",
                            component.bundleId(), component.controllerId()));
        }
        return AssertionOutcome.passed(expected);
    }
}
