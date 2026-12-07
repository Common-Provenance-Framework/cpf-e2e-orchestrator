package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.LinkedConnectorLookup;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.ConnectorLookup;
import org.commonprovenanceframework.e2e.scenario.validate.constraint.ComponentId;
import org.commonprovenanceframework.e2e.store.model.ConnectorAttribute;
import org.commonprovenanceframework.e2e.store.model.EdgeKind;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;
import jakarta.validation.constraints.NotBlank;

import lombok.RequiredArgsConstructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Checks that the latest version of a precursor links forward to each declared successor. The link is a
 * specialized forward connector. It specializes the connector that the successor used, carries the mandatory
 * attributes including the provenance service URI, is attributed to a receiver agent, and references the
 * bundle and the meta-component of the successor. The check fails when ingestion recorded no identifiers for
 * a declared precursor, or no connector of it for this successor. It also fails when the latest version has
 * no forward link.
 */
@ProvenanceAssertion("chain.forwardLink")
@RequiredArgsConstructor
public class ForwardLinkAssertion implements Assertion<ForwardLinkAssertion.Arguments> {

    public record Arguments(
            @NotBlank @ComponentId String component,
            @NotBlank @ComponentId String precursor
    ) {
    }

    private static final String RECEIVER = "receiverAgent";

    private final StoredComponentLookup lookup;
    private final LinkedConnectorLookup connectors;

    @Override
    public Class<Arguments> argumentType() {
        return Arguments.class;
    }

    @Override
    public AssertionOutcome assertThat(Arguments arguments, AssertionContext context) {
        return switch (connectors.forwardLink(arguments.component(), arguments.precursor(), context)) {
            case ConnectorLookup.Unavailable unavailable -> unavailable.outcome();
            case ConnectorLookup.Found link -> switch (lookup.traversalInformation(arguments.component(), context)) {
                case ComponentLookup.Unavailable unavailable -> unavailable.outcome();
                case ComponentLookup.Found receiver -> evaluate(arguments, link, receiver.component());
            };
        };
    }

    private AssertionOutcome evaluate(
            Arguments arguments,
            ConnectorLookup.Found link,
            StoredComponent receiver
    ) {
        String expected = String.format(
                "the latest version of '%s' linking forward to '%s' through a specialization of connector '%s'",
                arguments.precursor(), arguments.component(), link.allocatedId());

        StoredComponent sender = link.carrier();
        List<String> problems = new ArrayList<>();
        StoredConnector specialized = link.connector();
        List<ConnectorAttribute> missing = ConnectorAttributesAssertion.MANDATORY_FOR_SPEC_FORWARD.stream()
                .filter(attribute -> !specialized.carries(attribute))
                .toList();
        if (!missing.isEmpty()) {
            problems.add(String.format("%s missing %s", specialized.id(), missing));
        }

        Optional<String> receiverMeta = receiver.mainActivityMetaBundleId();
        Optional<String> referencedMeta = specialized.reference(ConnectorAttribute.REFERENCED_META_BUNDLE_ID);
        if (referencedMeta.isEmpty() || !referencedMeta.equals(receiverMeta)) {
            problems.add(String.format(
                    "referencedMetaBundleId %s while the receiver's main activity names %s",
                    referencedMeta.orElse("none"), receiverMeta.orElse("none")));
        }

        if (!attributedToReceiver(sender, specialized.id())) {
            problems.add(String.format("%s is attributed to no receiver agent", specialized.id()));
        }

        if (problems.isEmpty()) {
            return AssertionOutcome.passed(expected);
        }
        return AssertionOutcome.failed(expected, String.join("; ", problems), """
                A specialized forward connector carries the attributes the Common Provenance Model marks \
                mandatory, references the receiver's meta-component, and is attributed to the receiver agent.""");
    }

    private boolean attributedToReceiver(StoredComponent sender, String connectorId) {
        return sender.causesOf(EdgeKind.WAS_ATTRIBUTED_TO, connectorId).stream()
                .map(sender::node)
                .flatMap(Optional::stream)
                .anyMatch(node -> node.cpmTypes().contains(RECEIVER));
    }
}
