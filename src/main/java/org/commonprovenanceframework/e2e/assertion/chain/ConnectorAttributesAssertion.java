package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import org.commonprovenanceframework.e2e.store.model.ConnectorAttribute;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;
import jakarta.validation.constraints.NotBlank;

import lombok.RequiredArgsConstructor;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks that every backward connector and specialized forward connector carries the attributes that the CPM
 * marks as mandatory. A plain forward connector references nothing, so it is not checked.
 */
@ProvenanceAssertion("chain.connectorAttributes")
@RequiredArgsConstructor
public class ConnectorAttributesAssertion implements Assertion<ConnectorAttributesAssertion.Arguments> {

    public record Arguments(@NotBlank @ComponentId String component) {
    }

    // TODO: Check referencedBundleHashValue against an expected value once the specification says what it is computed over. Until then only its presence is checked.
    private static final List<ConnectorAttribute> MANDATORY_FOR_BACKWARD = List.of(
            ConnectorAttribute.REFERENCED_BUNDLE_ID,
            ConnectorAttribute.REFERENCED_META_BUNDLE_ID,
            ConnectorAttribute.REFERENCED_BUNDLE_SPEC_VERSION,
            ConnectorAttribute.REFERENCED_META_BUNDLE_SPEC_VERSION,
            ConnectorAttribute.REFERENCED_BUNDLE_HASH_VALUE,
            ConnectorAttribute.HASH_ALGORITHM);

    static final List<ConnectorAttribute> MANDATORY_FOR_SPEC_FORWARD = List.of(
            ConnectorAttribute.REFERENCED_BUNDLE_ID,
            ConnectorAttribute.REFERENCED_META_BUNDLE_ID,
            ConnectorAttribute.REFERENCED_BUNDLE_SPEC_VERSION,
            ConnectorAttribute.REFERENCED_META_BUNDLE_SPEC_VERSION,
            ConnectorAttribute.REFERENCED_BUNDLE_HASH_VALUE,
            ConnectorAttribute.HASH_ALGORITHM,
            ConnectorAttribute.PROVENANCE_SERVICE_URI);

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
        List<String> incomplete = new ArrayList<>();
        incomplete.addAll(incompleteAmong(stored.backwardConnectors(), MANDATORY_FOR_BACKWARD));
        incomplete.addAll(incompleteAmong(stored.specForwardConnectors(), MANDATORY_FOR_SPEC_FORWARD));

        int examined = stored.backwardConnectors().size() + stored.specForwardConnectors().size();
        String expected = String.format(
                "all %d referencing connector(s) of '%s' carry their mandatory attributes",
                examined, arguments.component());
        if (incomplete.isEmpty()) {
            return AssertionOutcome.passed(expected);
        }
        return AssertionOutcome.failed(expected, String.join("; ", incomplete),
                "The Common Provenance Model marks these attributes mandatory for a referencing connector.");
    }

    private List<String> incompleteAmong(List<StoredConnector> connectors, List<ConnectorAttribute> mandatory) {
        List<String> incomplete = new ArrayList<>();
        for (StoredConnector connector : connectors) {
            List<ConnectorAttribute> missing = mandatory.stream()
                    .filter(attribute -> !connector.carries(attribute))
                    .toList();
            if (!missing.isEmpty()) {
                incomplete.add(String.format("%s missing %s", connector.id(), missing));
            }
        }
        return incomplete;
    }
}
