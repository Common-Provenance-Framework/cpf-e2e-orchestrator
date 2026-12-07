package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import jakarta.validation.constraints.NotBlank;

import lombok.RequiredArgsConstructor;
import java.util.List;

/**
 * Checks that a component carries exactly the number of forward connectors that were requested when it was
 * finalized. Every forward connector it was finalized with must be among them.
 */
@ProvenanceAssertion("chain.forwardConnector")
@RequiredArgsConstructor
public class ForwardConnectorAssertion implements Assertion<ForwardConnectorAssertion.Arguments> {

    public record Arguments(@NotBlank @ComponentId String component) {
    }

    private final StoredComponentLookup lookup;

    @Override
    public Class<Arguments> argumentType() {
        return Arguments.class;
    }

    @Override
    public AssertionOutcome assertThat(Arguments arguments, AssertionContext context) {
        return switch (lookup.traversalInformation(arguments.component(), context)) {
            case ComponentLookup.Unavailable unavailable -> unavailable.outcome();
            case ComponentLookup.Found found -> evaluate(found.binding(), found.component(),
                    context.chain().forwardConnectorsOf(arguments.component()));
        };
    }

    private AssertionOutcome evaluate(ComponentBinding binding, StoredComponent stored, int requested) {
        List<String> present = stored.connectorIds(stored.forwardConnectors());
        List<String> missing = binding.connectorIds().stream().filter(id -> !present.contains(id)).toList();

        String expected = String.format("%d forward connector(s) of component '%s', among them %s",
                requested, binding.componentId(), binding.connectorIds());
        String actual = String.format("%d forward connector(s): %s", present.size(), present);
        if (!missing.isEmpty()) {
            return AssertionOutcome.failed(expected, actual, String.format(
                    "The component does not carry the outputs it was finalized with; missing %s.", missing));
        }
        if (present.size() != requested) {
            return AssertionOutcome.failed(expected, actual, String.format(
                    "The component carries %d forward connector(s), but %d were requested when it was finalized.",
                    present.size(), requested));
        }
        return AssertionOutcome.passed(expected);
    }
}
