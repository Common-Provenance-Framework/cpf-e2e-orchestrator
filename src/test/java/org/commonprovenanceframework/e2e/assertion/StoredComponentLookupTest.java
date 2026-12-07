package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.model.EdgeKind;
import org.commonprovenanceframework.e2e.store.model.Resolution;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredEdge;
import org.commonprovenanceframework.e2e.store.model.StoredMetaComponent;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.REFERENCED_META_BUNDLE_ID;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.commonprovenanceframework.e2e.support.StoredConnectorBuilder.connector;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StoredComponentLookupTest {

    private static final String META_COMPONENT_ID = "http://store/meta/solo-head-meta";
    private static final String GENERAL_ENTITY = "http://store/meta/solo-head";
    private static final String FIRST_VERSION_URI = "http://store/ns/solo-head-1a2b";
    private static final String SECOND_VERSION_URI = "http://store/ns/solo-head-1a2b-v2";

    private final ProvenanceStoreReader store = mock(ProvenanceStoreReader.class);
    private final StoredComponentLookup lookup = new StoredComponentLookup(store);

    private final ComponentBinding headBinding = binding("solo-head").build();

    @Test
    void traversalInformation_componentHasNoBinding_failsWithoutReading() {
        AssertionContext context = assertionContext("single-head");

        ComponentLookup result = lookup.traversalInformation("solo-head", context);

        assertThat(result).isInstanceOf(ComponentLookup.Unavailable.class);
        verifyNoInteractions(store);
    }

    @Test
    void latestTraversalInformation_secondVersionRevisesTheFirst_readsTheSecond() {
        AssertionContext context = assertionContext("single-head", headBinding);
        givenFirstVersionNamingTheMetaComponent();
        when(store.resolveMetaComponent(META_COMPONENT_ID)).thenReturn(new Resolution.Found<>(metaComponentRelating(
                new StoredEdge(EdgeKind.SPECIALIZATION_OF, FIRST_VERSION_URI, GENERAL_ENTITY),
                new StoredEdge(EdgeKind.SPECIALIZATION_OF, SECOND_VERSION_URI, GENERAL_ENTITY),
                new StoredEdge(EdgeKind.WAS_REVISION_OF, SECOND_VERSION_URI, FIRST_VERSION_URI))));
        StoredComponent secondVersion = storedComponent("solo-head-1a2b-v2").build();
        when(store.readTraversalInformation(headBinding.controllerId(), "solo-head-1a2b-v2"))
                .thenReturn(Optional.of(secondVersion));

        ComponentLookup result = lookup.latestTraversalInformation("solo-head", context);

        assertThat(result).isEqualTo(new ComponentLookup.Found(headBinding, secondVersion));
    }

    @Test
    void latestTraversalInformation_noVersionRevisesTheOther_fails() {
        AssertionContext context = assertionContext("single-head", headBinding);
        givenFirstVersionNamingTheMetaComponent();
        when(store.resolveMetaComponent(META_COMPONENT_ID)).thenReturn(new Resolution.Found<>(metaComponentRelating(
                new StoredEdge(EdgeKind.SPECIALIZATION_OF, FIRST_VERSION_URI, GENERAL_ENTITY),
                new StoredEdge(EdgeKind.SPECIALIZATION_OF, SECOND_VERSION_URI, GENERAL_ENTITY))));

        ComponentLookup result = lookup.latestTraversalInformation("solo-head", context);

        assertThat(result).isInstanceOf(ComponentLookup.Unavailable.class);
    }

    private void givenFirstVersionNamingTheMetaComponent() {
        StoredComponent firstVersion = storedComponent(headBinding.bundleId())
                .mainActivities(connector("solo-head-main-activity")
                        .reference(REFERENCED_META_BUNDLE_ID, META_COMPONENT_ID)
                        .build())
                .build();
        when(store.readTraversalInformation(headBinding.controllerId(), headBinding.bundleId()))
                .thenReturn(Optional.of(firstVersion));
    }

    private static StoredMetaComponent metaComponentRelating(StoredEdge... edges) {
        return new StoredMetaComponent(META_COMPONENT_ID, Map.of(), List.of(edges), Set.of(), List.of());
    }
}
