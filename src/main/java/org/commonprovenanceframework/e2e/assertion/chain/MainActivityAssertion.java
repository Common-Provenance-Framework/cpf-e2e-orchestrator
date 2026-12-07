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
import java.util.List;

/**
 * Checks that a component has exactly one main activity and that it carries the attributes that the CPM marks
 * as mandatory.
 */
@ProvenanceAssertion("chain.mainActivity")
@RequiredArgsConstructor
public class MainActivityAssertion implements Assertion<MainActivityAssertion.Arguments> {

    public record Arguments(@NotBlank @ComponentId String component) {
    }

    private static final List<ConnectorAttribute> MANDATORY = List.of(
            ConnectorAttribute.REFERENCED_META_BUNDLE_ID,
            ConnectorAttribute.REFERENCED_META_BUNDLE_SPEC_VERSION);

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
        String expected = String.format("""
                component '%s' documents exactly one main activity carrying its mandatory \
                attributes""", arguments.component());

        if (stored.mainActivities().size() != 1) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("%d main activities", stored.mainActivities().size()),
                    "A finalized provenance component documents exactly one activity.");
        }

        StoredConnector mainActivity = stored.mainActivities().getFirst();
        List<ConnectorAttribute> missing = MANDATORY.stream()
                .filter(attribute -> !mainActivity.carries(attribute))
                .toList();
        if (!missing.isEmpty()) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("%s missing %s", mainActivity.id(), missing),
                    "The Common Provenance Model marks these attributes mandatory for a main activity.");
        }
        return AssertionOutcome.passed(expected);
    }
}
