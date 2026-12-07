package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.UnreadableComponentException;
import org.commonprovenanceframework.e2e.store.model.Resolution;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredMetaComponent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.BiFunction;

/**
 * Reads a scenario component from the Store. It can read the traversal information, the latest recorded
 * version in full, or the traversal information of the latest version that the meta-component names. All
 * checks use it, so a component that cannot be read is reported the same way everywhere. The lookup fails
 * when ingestion recorded no identifiers for the component.
 */
@Component
@RequiredArgsConstructor
public class StoredComponentLookup {

    private final ProvenanceStoreReader store;

    public ComponentLookup traversalInformation(String component, AssertionContext context) {
        return lookup(component, context, "the traversal information", store::readTraversalInformation);
    }

    public ComponentLookup latestRecorded(String component, AssertionContext context) {
        return lookup(component, context, "the latest recorded version", (controllerId, bundleId) -> store.readComponent(
                controllerId, context.binding(component).map(ComponentBinding::latestVersionId).orElse(bundleId)));
    }

    public ComponentLookup latestTraversalInformation(String component, AssertionContext context) {
        return switch (traversalInformation(component, context)) {
            case ComponentLookup.Unavailable unavailable -> unavailable;
            case ComponentLookup.Found first -> latestVersionOf(first.component())
                    .map(latest -> lookup(component, context, "the latest traversal information",
                            (controllerId, bundleId) -> store.readTraversalInformation(controllerId, latest)))
                    .orElseGet(() -> new ComponentLookup.Unavailable(AssertionOutcome.failed(
                            String.format(
                                    "the latest version of '%s' resolved through its meta-component",
                                    first.binding().bundleId()),
                            "no single version that no other version revises",
                            """
                                    The latest version of a component is found through the meta-component its \
                                    main activity references, where its versions are related via the PROV revision \
                                    relation.""")));
        };
    }

    public static AssertionOutcome missingBinding(String component) {
        return AssertionOutcome.failed(
                String.format("identifiers recorded by ingestion for component '%s'", component),
                "ingestion recorded none",
                String.format("""
                        Ingestion finished without recording the identifiers of component '%s', \
                        so nothing could be read for it.""", component));
    }

    public static AssertionOutcome noMetaComponentNamed(String expected) {
        return AssertionOutcome.failed(expected, "a main activity naming no meta-component", """
                The link between a finalized provenance component and its metadata is \
                realized by the cpm:referencedMetaBundleId of its main activity.""");
    }

    private Optional<String> latestVersionOf(StoredComponent first) {
        Optional<StoredMetaComponent> meta = first.mainActivityMetaBundleId()
                .map(store::resolveMetaComponent)
                .flatMap(resolution ->
                        resolution instanceof Resolution.Found<StoredMetaComponent>(StoredMetaComponent content)
                                ? Optional.of(content)
                                : Optional.empty());
        String namespace = first.bundleUri().substring(0, first.bundleUri().length() - first.bundleId().length());
        return meta.flatMap(versions -> versions.latestVersionOf(first.bundleUri()))
                .filter(latest -> latest.startsWith(namespace))
                .map(latest -> latest.substring(namespace.length()));
    }

    private ComponentLookup lookup(
            String component,
            AssertionContext context,
            String granularity,
            BiFunction<String, String, Optional<StoredComponent>> retrieval
    ) {
        Optional<ComponentBinding> binding = context.binding(component);
        if (binding.isEmpty()) {
            return new ComponentLookup.Unavailable(missingBinding(component));
        }

        ComponentBinding finalized = binding.get();
        Optional<StoredComponent> stored;
        try {
            stored = retrieval.apply(finalized.controllerId(), finalized.bundleId());
        } catch (UnreadableComponentException e) {
            return new ComponentLookup.Unavailable(AssertionOutcome.failed(
                    String.format("readable %s of '%s'", granularity, finalized.bundleId()),
                    "a document that cannot be parsed",
                    e.getMessage()));
        }
        if (stored.isEmpty()) {
            return new ComponentLookup.Unavailable(AssertionOutcome.failed(
                    String.format("%s of '%s'", granularity, finalized.bundleId()),
                    "nothing was served",
                    String.format(
                            "The store did not serve %s of component '%s'.",
                            granularity, finalized.bundleId())));
        }
        return new ComponentLookup.Found(finalized, stored.get());
    }
}
