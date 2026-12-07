package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import org.commonprovenanceframework.e2e.store.model.EdgeKind;
import org.commonprovenanceframework.e2e.store.model.NodeKind;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredNode;
import jakarta.validation.constraints.NotBlank;

import lombok.RequiredArgsConstructor;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Checks that every described object in a component carries the external identifier it was recorded with. The
 * identifier is either the cpm:externalId of the entity itself, or the cpm:externalId of an entity of type
 * cpm:id. In the second case the entity is marked with cpm:hasId, and the cpm:id entity is an alternate of
 * it. Every node that holds a recorded identifier as its own cpm:externalId must also be a PROV entity. This
 * includes an entity of type cpm:id. The kind of the entity marked with cpm:hasId is not checked.
 * <p>
 * The scenario decides if a component documents described objects, through the generated described objects it
 * declares. The check skips a component that declares none. It fails a component that declares some when
 * ingestion recorded no identifiers for it, or a different number of external identifiers than it declares.
 */
@ProvenanceAssertion("chain.describedObjects")
@RequiredArgsConstructor
public class DescribedObjectsAssertion implements Assertion<DescribedObjectsAssertion.Arguments> {

    public record Arguments(@NotBlank @ComponentId String component) {
    }

    private static final String EXTERNAL_ID = "externalId";
    private static final String EXTERNAL_ID_TYPE = "externalIdType";
    private static final String HAS_ID = "hasId";
    private static final String IDENTIFIER = "id";

    private final StoredComponentLookup lookup;

    @Override
    public Class<Arguments> argumentType() {
        return Arguments.class;
    }

    @Override
    public AssertionOutcome assertThat(Arguments arguments, AssertionContext context) {
        String component = arguments.component();
        int declared = context.chain().describedObjectsOf(component);
        if (declared == 0) {
            return AssertionOutcome.skipped(String.format(
                    "Component '%s' documents no described object, so there is no identifier to look for.",
                    component));
        }
        Optional<ComponentBinding> binding = context.binding(component);
        if (binding.isEmpty()) {
            return StoredComponentLookup.missingBinding(component);
        }
        List<String> recorded = binding.get().describedObjectIds();
        if (recorded.size() != declared) {
            return AssertionOutcome.failed(
                    String.format("the external identifiers of the %d described object(s) declared for component '%s'",
                            declared, component),
                    String.format("ingestion recorded %d: %s", recorded.size(), recorded),
                    String.format("""
                            Ingestion recorded %d external identifier(s) for the %d described object(s) declared \
                            for component '%s', so they could not be checked.""", recorded.size(), declared, component));
        }
        return switch (lookup.latestRecorded(arguments.component(), context)) {
            case ComponentLookup.Unavailable unavailable -> unavailable.outcome();
            case ComponentLookup.Found found -> evaluate(found.binding(), found.component());
        };
    }

    private AssertionOutcome evaluate(ComponentBinding binding, StoredComponent stored) {
        String expected = String.format(
                "the %d described object(s) of '%s' identified by the external identifiers they were recorded with",
                binding.describedObjectIds().size(), binding.componentId());

        List<String> unattached = binding.describedObjectIds().stream()
                .filter(externalId -> !attached(stored, externalId))
                .toList();
        if (!unattached.isEmpty()) {
            return AssertionOutcome.failed(expected, String.format("no entity identified by %s", unattached), """
                    A described object is a PROV entity whose identifier is attached either as its own \
                    cpm:externalId, or through cpm:hasId and an alternate entity of type cpm:id carrying \
                    cpm:externalId and cpm:externalIdType.""");
        }
        List<String> kindFindings = binding.describedObjectIds().stream()
                .flatMap(externalId -> stored.nodes().stream()
                        .filter(node -> node.attribute(EXTERNAL_ID).contains(externalId))
                        .filter(node -> !node.kinds().contains(NodeKind.ENTITY))
                        .map(node -> String.format("'%s' is carried by '%s', a PROV %s",
                                externalId, node.id(), kindsOf(node))))
                .toList();
        if (kindFindings.isEmpty()) {
            return AssertionOutcome.passed(expected);
        }
        return AssertionOutcome.failed(expected, String.join("; ", kindFindings), """
                This check expects every node that carries a described object's identifier as cpm:externalId, \
                an identifier entity of type cpm:id included, to be declared as a PROV entity.""");
    }

    private String kindsOf(StoredNode node) {
        return Arrays.stream(NodeKind.values())
                .filter(node.kinds()::contains)
                .map(kind -> kind.name().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(" and "));
    }

    private boolean attached(StoredComponent stored, String externalId) {
        boolean onTheEntity = stored.nodes().stream()
                .filter(node -> !node.cpmTypes().contains(IDENTIFIER))
                .anyMatch(node -> node.attribute(EXTERNAL_ID).contains(externalId));
        return onTheEntity || stored.nodes().stream()
                .filter(node -> node.cpmTypes().contains(IDENTIFIER))
                .filter(identifier -> identifier.attribute(EXTERNAL_ID).contains(externalId))
                .filter(identifier -> !identifier.attribute(EXTERNAL_ID_TYPE).isEmpty())
                .anyMatch(identifier -> alternatesOf(stored, identifier.id()).stream()
                        .map(stored::node)
                        .flatMap(Optional::stream)
                        .anyMatch(this::marksAnIdentifierEntity));
    }

    private boolean marksAnIdentifierEntity(StoredNode entity) {
        return entity.attribute(HAS_ID).stream().anyMatch("true"::equalsIgnoreCase);
    }

    private List<String> alternatesOf(StoredComponent stored, String nodeId) {
        return Stream.concat(
                        stored.causesOf(EdgeKind.ALTERNATE_OF, nodeId).stream(),
                        stored.effectsOf(EdgeKind.ALTERNATE_OF, nodeId).stream())
                .toList();
    }
}
