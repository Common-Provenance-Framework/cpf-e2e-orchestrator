package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.model.Resolution;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredMetaComponent;
import jakarta.validation.constraints.NotBlank;

import lombok.RequiredArgsConstructor;
import java.util.Optional;

/**
 * Checks that the meta-component of a component is a single bundle. The bundle must declare exactly the
 * identifier it was requested by, and its graph must be valid under PROV-CONSTRAINTS. The check reads the
 * meta-component that the main activity of the first version names by a qualified name. It never skips.
 */
@ProvenanceAssertion("chain.metaComponentValid")
@RequiredArgsConstructor
public class MetaComponentValidAssertion implements Assertion<MetaComponentValidAssertion.Arguments> {

    public record Arguments(@NotBlank @ComponentId String component) {
    }

    private static final String IDENTIFIER_REASON =
            "A meta-component identifier must resolve to a single bundle that declares exactly that identifier.";
    private static final String RESOLUTION_REASON =
            "The meta-component named by the main activity must be served at its identifier.";

    private final StoredComponentLookup lookup;
    private final ProvenanceStoreReader store;

    @Override
    public Class<Arguments> argumentType() {
        return Arguments.class;
    }

    @Override
    public AssertionOutcome assertThat(Arguments arguments, AssertionContext context) {
        return switch (lookup.traversalInformation(arguments.component(), context)) {
            case ComponentLookup.Unavailable unavailable -> unavailable.outcome();
            case ComponentLookup.Found found -> evaluate(arguments.component(), found.component());
        };
    }

    private AssertionOutcome evaluate(String component, StoredComponent stored) {
        String expected = String.format("""
                the meta-component named by the main activity of '%s' is a single bundle declaring the identifier \
                it was requested by and is valid according to PROV-CONSTRAINTS""", component);

        Optional<String> identifier = stored.mainActivityMetaBundleId();
        if (identifier.isEmpty()) {
            return StoredComponentLookup.noMetaComponentNamed(expected);
        }

        String requested = identifier.get();
        return switch (store.resolveMetaComponent(requested)) {
            case Resolution.Found<StoredMetaComponent> found -> judge(expected, requested, found.content());
            case Resolution.NotFound<StoredMetaComponent> notFound -> AssertionOutcome.failed(expected,
                    String.format("meta-component '%s' does not resolve", requested), RESOLUTION_REASON);
            case Resolution.ServiceFailed<StoredMetaComponent> failed -> AssertionOutcome.failed(expected,
                    String.format("meta-component '%s' could not be requested: the service %s",
                            requested, failed.observation()),
                    RESOLUTION_REASON);
            case Resolution.Unreadable<StoredMetaComponent> unreadable -> AssertionOutcome.failed(expected,
                    String.format("meta-component '%s' cannot be read: %s", requested, unreadable.reason()),
                    IDENTIFIER_REASON);
        };
    }

    private AssertionOutcome judge(String expected, String requested, StoredMetaComponent meta) {
        if (!requested.equals(meta.bundleUri())) {
            return AssertionOutcome.failed(expected,
                    String.format("meta-component '%s' resolves to bundle '%s'", requested, meta.bundleUri()),
                    IDENTIFIER_REASON);
        }
        if (!meta.constraintViolations().isEmpty()) {
            return AssertionOutcome.failed(expected,
                    String.format("meta-component '%s' is invalid: %s",
                            requested, String.join("; ", meta.constraintViolations())),
                    """
                    A meta-component is a provenance component, so its graph must be valid according to \
                    PROV-CONSTRAINTS.""");
        }
        return AssertionOutcome.passed(expected);
    }
}
