package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.model.ConnectorAttribute;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredConnector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Checks that a connector references a stored component correctly. The connector must name the bundle of the
 * component and the meta-component that its main activity names. It must also carry a hash value and the name
 * of the hash algorithm. This class does not check if the hash value is correct. Every check of a backward
 * connector reference uses this class, so a wrong reference is reported the same way everywhere.
 */
@Component
@RequiredArgsConstructor
public class ConnectorReferenceCheck {

    private final StoredComponentLookup lookup;

    public AssertionOutcome check(
            String expected,
            StoredConnector connector,
            ComponentBinding referenced,
            AssertionContext context
    ) {
        Optional<String> bundle = connector.value(ConnectorAttribute.REFERENCED_BUNDLE_ID);
        if (bundle.isEmpty()) {
            return AssertionOutcome.failed(expected, "no referencedBundleId",
                    "The backward connector carries no reference to the component it was derived from.");
        }
        if (!bundle.get().equals(referenced.bundleId())) {
            return AssertionOutcome.failed(expected, bundle.get(),
                    "The backward connector references a different component than the scenario links to.");
        }
        return switch (lookup.traversalInformation(referenced.componentId(), context)) {
            case ComponentLookup.Unavailable unavailable -> unavailable.outcome();
            case ComponentLookup.Found found -> referencesMetaComponent(expected, connector, found.component());
        };
    }

    private AssertionOutcome referencesMetaComponent(
            String expected,
            StoredConnector connector,
            StoredComponent component
    ) {
        Optional<String> named = component.mainActivityMetaBundleId();
        Optional<String> meta = connector.reference(ConnectorAttribute.REFERENCED_META_BUNDLE_ID);
        if (meta.isEmpty() || !meta.equals(named)) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("referencedMetaBundleId %s while the precursor's main activity names %s",
                            meta.orElse("none"), named.orElse("none")),
                    """
                    The link between a finalized provenance component and its metadata is \
                    realized by the cpm:referencedMetaBundleId of the backward connector and of the main \
                    activity.""");
        }
        return carriesHash(expected, connector);
    }

    private AssertionOutcome carriesHash(String expected, StoredConnector connector) {
        // TODO: Check the hash value against an expected value once the specification says what it is computed over. Until then only its presence is checked.
        List<String> missing = new ArrayList<>();
        if (!connector.carries(ConnectorAttribute.REFERENCED_BUNDLE_HASH_VALUE)) {
            missing.add("no referencedBundleHashValue");
        }
        if (!connector.carries(ConnectorAttribute.HASH_ALGORITHM)) {
            missing.add("no hashAlg");
        }
        if (!missing.isEmpty()) {
            return AssertionOutcome.failed(expected, String.join(" and ", missing), """
                    A backward connector carries the hash value of the component it references and the \
                    algorithm it was computed with.""");
        }
        return AssertionOutcome.passed(expected);
    }
}
