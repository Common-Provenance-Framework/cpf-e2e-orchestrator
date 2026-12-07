package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;

/**
 * Checks that a component at the start of a chain has no backward connector.
 */
@ProvenanceAssertion("chain.chainHead")
@RequiredArgsConstructor
public class ChainHeadAssertion implements Assertion<ChainHeadAssertion.Arguments> {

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
            case ComponentLookup.Found found -> evaluate(arguments, found.component());
        };
    }

    private AssertionOutcome evaluate(Arguments arguments, StoredComponent stored) {
        String expected = String.format(
                "component '%s' begins a chain and has no backward connector",
                arguments.component());
        if (stored.backwardConnectors().isEmpty()) {
            return AssertionOutcome.passed(expected);
        }
        return AssertionOutcome.failed(
                expected,
                String.format(
                        "%d backward connector(s): %s",
                        stored.backwardConnectors().size(), stored.connectorIds(stored.backwardConnectors())),
                """
                A component beginning a provenance chain documents no traceable input, so \
                its traversal information contains no backward connector.""");
    }
}
