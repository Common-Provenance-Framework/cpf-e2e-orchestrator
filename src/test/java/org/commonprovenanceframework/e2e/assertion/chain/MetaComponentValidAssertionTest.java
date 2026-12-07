package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ComponentLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.model.Resolution;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredMetaComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.store.model.ConnectorAttribute.REFERENCED_META_BUNDLE_ID;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.commonprovenanceframework.e2e.support.StoredComponentBuilder.storedComponent;
import static org.commonprovenanceframework.e2e.support.StoredConnectorBuilder.connector;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MetaComponentValidAssertionTest {

    private static final String META_COMPONENT_ID = "http://store-a/documents/meta/solo-head-1a2b_meta";

    private final StoredComponentLookup storedComponents = mock(StoredComponentLookup.class);
    private final ProvenanceStoreReader store = mock(ProvenanceStoreReader.class);
    private final MetaComponentValidAssertion assertion = new MetaComponentValidAssertion(storedComponents, store);

    private final ComponentBinding headBinding = binding("solo-head").build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @BeforeEach
    void headNamesItsMetaComponent() {
        StoredComponent servedHead = storedComponent(headBinding.bundleId())
                .mainActivities(connector("solo-head-main-activity")
                        .reference(REFERENCED_META_BUNDLE_ID, META_COMPONENT_ID)
                        .build())
                .build();
        when(storedComponents.traversalInformation("solo-head", context))
                .thenReturn(new ComponentLookup.Found(headBinding, servedHead));
    }

    @Test
    void assertThat_metaComponentIsValidUnderItsIdentifier_passes() {
        when(store.resolveMetaComponent(META_COMPONENT_ID))
                .thenReturn(new Resolution.Found<>(metaComponentViolating(List.of())));

        AssertionOutcome outcome = assertion.assertThat(new MetaComponentValidAssertion.Arguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_metaComponentViolatesProvConstraints_fails() {
        when(store.resolveMetaComponent(META_COMPONENT_ID)).thenReturn(new Resolution.Found<>(
                metaComponentViolating(List.of("a strict cycle among the events it describes"))));

        AssertionOutcome outcome = assertion.assertThat(new MetaComponentValidAssertion.Arguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    @Test
    void assertThat_metaComponentDoesNotResolve_fails() {
        when(store.resolveMetaComponent(META_COMPONENT_ID)).thenReturn(new Resolution.NotFound<>());

        AssertionOutcome outcome = assertion.assertThat(new MetaComponentValidAssertion.Arguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    private static StoredMetaComponent metaComponentViolating(List<String> constraintViolations) {
        return new StoredMetaComponent(META_COMPONENT_ID, Map.of(), List.of(), Set.of(), constraintViolations);
    }
}
