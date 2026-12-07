package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.ConnectorLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.scenario.chain.ConnectorAllocation;
import org.commonprovenanceframework.e2e.store.model.ConnectorAttribute;
import org.commonprovenanceframework.e2e.store.model.EdgeKind;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Finds the connector that links two scenario components in the component that the Store serves. All checks
 * use it, so they find a linked connector in the same way. The connector allocation and the identifiers
 * recorded by ingestion decide which connector of the precursor a link uses. The backward connector of a link
 * is the connector with that identifier in the component. The forward link is the first specialized forward
 * connector in the latest version of the precursor that specializes that connector and references the
 * component. The lookup fails when ingestion recorded no identifiers for a component or no connector for the
 * link, when the Store does not serve the component, or when the connector is not found. It only finds the
 * connector and does not judge it.
 */
@Component
@RequiredArgsConstructor
public class LinkedConnectorLookup {

    private final StoredComponentLookup lookup;
    private final ConnectorAllocation allocation;

    public ConnectorLookup backward(String component, String precursor, AssertionContext context) {
        Optional<ComponentBinding> sender = context.binding(precursor);
        if (sender.isEmpty()) {
            return new ConnectorLookup.Unavailable(StoredComponentLookup.missingBinding(precursor));
        }
        Optional<String> allocated = allocation.consumedBy(component, precursor, context.chain(), sender.get().connectorIds());
        if (allocated.isEmpty()) {
            return new ConnectorLookup.Unavailable(unallocated(component, precursor, sender.get().connectorIds()));
        }

        return switch (lookup.traversalInformation(component, context)) {
            case ComponentLookup.Unavailable unavailable -> new ConnectorLookup.Unavailable(unavailable.outcome());
            case ComponentLookup.Found found -> backwardConnector(found.component(), allocated.get())
                    .<ConnectorLookup>map(connector ->
                            new ConnectorLookup.Found(sender.get(), allocated.get(), found.component(), connector))
                    .orElseGet(() -> new ConnectorLookup.Unavailable(AssertionOutcome.failed(
                            String.format("backward connector '%s' that component '%s' received from '%s'",
                                    allocated.get(), component, precursor),
                            found.component().connectorIds(found.component().backwardConnectors()).toString(),
                            String.format("Component '%s' does not carry the connector it received from '%s'.",
                                    component, precursor))));
        };
    }

    public ConnectorLookup forwardLink(String component, String precursor, AssertionContext context) {
        Optional<ComponentBinding> sender = context.binding(precursor);
        if (sender.isEmpty()) {
            return new ConnectorLookup.Unavailable(StoredComponentLookup.missingBinding(precursor));
        }
        Optional<String> allocated = allocation.consumedBy(component, precursor, context.chain(), sender.get().connectorIds());
        if (allocated.isEmpty()) {
            return new ConnectorLookup.Unavailable(unallocated(component, precursor, sender.get().connectorIds()));
        }
        Optional<ComponentBinding> receiver = context.binding(component);
        if (receiver.isEmpty()) {
            return new ConnectorLookup.Unavailable(StoredComponentLookup.missingBinding(component));
        }

        return switch (lookup.latestTraversalInformation(precursor, context)) {
            case ComponentLookup.Unavailable unavailable -> new ConnectorLookup.Unavailable(unavailable.outcome());
            case ComponentLookup.Found found -> {
                StoredComponent latest = found.component();
                yield latest.specForwardConnectors().stream()
                        .filter(candidate -> latest.hasEdge(EdgeKind.SPECIALIZATION_OF, candidate.id(), allocated.get()))
                        .filter(candidate -> candidate.value(ConnectorAttribute.REFERENCED_BUNDLE_ID)
                                .filter(receiver.get().bundleId()::equals).isPresent())
                        .findFirst()
                        .<ConnectorLookup>map(link ->
                                new ConnectorLookup.Found(receiver.get(), allocated.get(), latest, link))
                        .orElseGet(() -> new ConnectorLookup.Unavailable(AssertionOutcome.failed(
                                String.format("""
                                        the latest version of '%s' linking forward to '%s' through a \
                                        specialization of connector '%s'""",
                                        precursor, component, allocated.get()),
                                String.format("specialized forward connectors %s",
                                        latest.connectorIds(latest.specForwardConnectors())),
                                """
                                A forward link is a specialized forward connector in the sender's \
                                component that specializes the connector the receiver consumed and references the \
                                receiver's component.""")));
            }
        };
    }

    private static AssertionOutcome unallocated(String component, String precursor, List<String> connectorIds) {
        return AssertionOutcome.failed(
                String.format("a connector of precursor '%s' allocated to component '%s'", precursor, component),
                String.format("connectors %s recorded by ingestion for '%s'", connectorIds, precursor),
                String.format("""
                        Ingestion recorded no connector of precursor '%s' for component '%s', \
                        so the link could not be checked.""",
                        precursor, component));
    }

    private static Optional<StoredConnector> backwardConnector(StoredComponent stored, String connectorId) {
        return stored.backwardConnectors().stream()
                .filter(candidate -> candidate.id().equals(connectorId))
                .findFirst();
    }
}
