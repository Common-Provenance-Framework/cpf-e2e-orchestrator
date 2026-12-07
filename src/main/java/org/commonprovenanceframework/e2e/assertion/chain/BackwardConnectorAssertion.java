package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.ConnectorReferenceCheck;
import org.commonprovenanceframework.e2e.assertion.LinkedConnectorLookup;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ConnectorLookup;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import jakarta.validation.constraints.NotBlank;

import lombok.RequiredArgsConstructor;

/**
 * Checks that a component carries a backward connector for each declared precursor. The connector must
 * reference the bundle of the precursor and the meta-component that its main activity names. It must also
 * carry a hash value and the name of its algorithm. The check fails when ingestion recorded no identifiers
 * for a declared precursor, or no connector of the precursor for this component.
 */
@ProvenanceAssertion("chain.backwardConnector")
@RequiredArgsConstructor
public class BackwardConnectorAssertion implements Assertion<BackwardConnectorAssertion.Arguments> {

    public record Arguments(
            @NotBlank @ComponentId String component,
            @NotBlank @ComponentId String precursor
    ) {
    }

    private final LinkedConnectorLookup connectors;
    private final ConnectorReferenceCheck references;

    @Override
    public Class<Arguments> argumentType() {
        return Arguments.class;
    }

    @Override
    public AssertionOutcome assertThat(Arguments arguments, AssertionContext context) {
        return switch (connectors.backward(arguments.component(), arguments.precursor(), context)) {
            case ConnectorLookup.Unavailable unavailable -> unavailable.outcome();
            case ConnectorLookup.Found found -> references.check(
                    String.format("""
                            backward connector '%s' referencing component '%s' and its meta-component, \
                            with a hash value and its algorithm""",
                            found.allocatedId(), found.referenced().bundleId()),
                    found.connector(), found.referenced(), context);
        };
    }
}
