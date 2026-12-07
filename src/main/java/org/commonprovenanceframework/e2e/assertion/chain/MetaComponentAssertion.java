package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.model.EdgeKind;
import org.commonprovenanceframework.e2e.store.model.Resolution;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredMetaComponent;
import jakarta.validation.constraints.NotBlank;

import lombok.RequiredArgsConstructor;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Checks that the meta-component named by the main activity records the component as a version. The version
 * has the type prov:bundle, specializes the general entity of the component, and belongs to a single revision
 * chain.
 */
@ProvenanceAssertion("chain.metaComponent")
@RequiredArgsConstructor
public class MetaComponentAssertion implements Assertion<MetaComponentAssertion.Arguments> {

    public record Arguments(@NotBlank @ComponentId String component) {
    }

    private static final String BUNDLE = "http://www.w3.org/ns/prov#bundle";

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
            case ComponentLookup.Found found -> evaluate(arguments, found.component());
        };
    }

    private AssertionOutcome evaluate(Arguments arguments, StoredComponent stored) {
        String expected = String.format(
                "the meta-component of '%s' recording it as a version of the component", arguments.component());

        Optional<String> identifier = stored.mainActivityMetaBundleId();
        if (identifier.isEmpty()) {
            return StoredComponentLookup.noMetaComponentNamed(expected);
        }

        return switch (store.resolveMetaComponent(identifier.get())) {
            case Resolution.Found<StoredMetaComponent> found -> recordsVersion(expected, stored.bundleUri(), found.content());
            case Resolution.Unreadable<StoredMetaComponent> unreadable ->
                    AssertionOutcome.failed(expected, "a meta-component that cannot be parsed", unreadable.reason());
            case Resolution.NotFound<StoredMetaComponent> notFound -> nothingServed(expected, identifier.get());
            case Resolution.ServiceFailed<StoredMetaComponent> failed -> nothingServed(expected, identifier.get());
        };
    }

    private AssertionOutcome nothingServed(String expected, String identifier) {
        return AssertionOutcome.failed(expected, String.format("nothing served for '%s'", identifier),
                "The identifier of a meta-component must resolve to its content.");
    }

    private AssertionOutcome recordsVersion(String expected, String version, StoredMetaComponent meta) {
        if (!meta.contains(version)) {
            return AssertionOutcome.failed(expected, String.format("no entity '%s'", version), """
                    The meta-component links to a component through the identifier of the entity \
                    representing that specific version of it.""");
        }

        Set<String> types = meta.types().get(version);
        if (types.stream().noneMatch(BUNDLE::equalsIgnoreCase)) {
            return AssertionOutcome.failed(expected, String.format("'%s' typed %s", version, types),
                    "Each version of a component is typed prov:bundle.");
        }

        List<String> generals = meta.causesOf(EdgeKind.SPECIALIZATION_OF, version);
        if (generals.isEmpty()) {
            return AssertionOutcome.failed(expected, String.format("'%s' specializing no general entity", version),
                    """
                    Each version is a specialization of the general entity representing \
                    the component.""");
        }

        List<String> versions = meta.effectsOf(EdgeKind.SPECIALIZATION_OF, generals.getFirst());
        List<String> originals = versions.stream()
                .filter(candidate -> meta.causesOf(EdgeKind.WAS_REVISION_OF, candidate).stream()
                        .noneMatch(versions::contains))
                .toList();
        if (originals.size() != 1) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("%d version(s) revising no other version: %s", originals.size(), originals),
                    """
                    The versions of a component are related via the PROV revision \
                    relation.""");
        }
        return AssertionOutcome.passed(expected);
    }
}
