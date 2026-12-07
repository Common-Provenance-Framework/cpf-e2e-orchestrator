package org.commonprovenanceframework.e2e.scenario.load.model;

import org.commonprovenanceframework.e2e.organization.Organization;
import org.commonprovenanceframework.e2e.scenario.chain.ProvenanceChainGraph;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;

import java.util.List;
import java.util.Map;

public record ParsedScenario(
        ScenarioLocation location,
        Scenario scenario,
        Map<String, Organization> organizations,
        ProvenanceChainGraph chain,
        List<ExpectationSpec> expectations
) {

    public String id() {
        return location.id();
    }
}
