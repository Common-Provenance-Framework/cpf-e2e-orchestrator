package org.commonprovenanceframework.e2e.scenario.load;

import org.commonprovenanceframework.e2e.organization.Organization;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLoadFailure;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScenarioCatalogTest {

    private final ScenarioParser parser = new ScenarioParser();
    private final ScenarioLocationProvider locations = mock(ScenarioLocationProvider.class);
    private final ScenarioCatalog catalog = new ScenarioCatalog(locations, parser,
            ScenarioFixtures.structuralValidator(), ScenarioFixtures.organizationRegistry(),
            ScenarioFixtures.profileRegistry());

    @Test
    void load_scenarioThatValidates_isLoadedWithItsOrganizations() {
        when(locations.locations()).thenReturn(List.of(ScenarioFixtures.fixtureLocation("valid-expectation")));

        catalog.load();

        assertThat(catalog.all()).extracting(ParsedScenario::id).containsExactly("valid-expectation");
        assertThat(catalog.all().getFirst().organizations())
                .containsOnlyKeys("org")
                .extractingByKey("org")
                .extracting(Organization::id)
                .isEqualTo("org-a");
        assertThat(catalog.all().getFirst().expectations()).extracting(ExpectationSpec::name)
                .containsExactly("available");
        assertThat(catalog.failures()).isEmpty();
    }

    @Test
    void load_scenarioThatDoesNotValidate_isRecordedAsAFailure() {
        when(locations.locations()).thenReturn(List.of(ScenarioFixtures.fixtureLocation("cyclic-chain")));

        catalog.load();

        assertThat(catalog.all()).isEmpty();
        assertThat(catalog.failures()).singleElement().extracting(ScenarioLoadFailure::id).isEqualTo("cyclic-chain");
    }
}
