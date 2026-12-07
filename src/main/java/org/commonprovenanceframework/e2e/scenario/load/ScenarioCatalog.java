package org.commonprovenanceframework.e2e.scenario.load;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.commonprovenanceframework.e2e.assertion.DeclaredChain;
import org.commonprovenanceframework.e2e.organization.Organization;
import org.commonprovenanceframework.e2e.organization.OrganizationRegistry;
import org.commonprovenanceframework.e2e.profile.AssertionProfileRegistry;
import org.commonprovenanceframework.e2e.scenario.chain.ProvenanceChainGraph;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLoadFailure;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLocation;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioValidator;
import org.commonprovenanceframework.e2e.scenario.validate.model.ValidationResult;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScenarioCatalog {

    private final ScenarioLocationProvider locationProvider;
    private final ScenarioParser parser;
    private final ScenarioValidator validator;
    private final OrganizationRegistry organizations;
    private final AssertionProfileRegistry profiles;

    private final Map<String, ParsedScenario> scenarios = new LinkedHashMap<>();
    private final List<ScenarioLoadFailure> failures = new ArrayList<>();

    @PostConstruct
    void load() {
        for (ScenarioLocation location : locationProvider.locations()) {
            try {
                Scenario scenario = parser.parse(location);
                ValidationResult validation = validator.validate(scenario);
                if (!validation.ok()) {
                    skip(location, String.format("%s: %s", location.describe(), validation.describe()));
                    continue;
                }
                Map<String, Organization> assignment = organizations.assign(scenario);
                ProvenanceChainGraph chain = ProvenanceChainGraph.of(scenario.ingestion().components());
                scenarios.put(location.id(), new ParsedScenario(location, scenario, assignment, chain,
                        expectationsOf(scenario, chain)));
                log.info("Loaded scenario '{}' from {} with organizations {}",
                        location.id(), location.describe(), describe(assignment));
            } catch (ScenarioParseException e) {
                skip(location, e.getMessage());
            }
        }

        if (scenarios.isEmpty()) {
            log.warn("No scenarios were discovered");
        }
    }

    public List<ParsedScenario> all() {
        return List.copyOf(scenarios.values());
    }

    public List<ScenarioLoadFailure> failures() {
        return List.copyOf(failures);
    }

    private List<ExpectationSpec> expectationsOf(Scenario scenario, ProvenanceChainGraph chain) {
        List<ExpectationSpec> expectations = new ArrayList<>();
        if (scenario.assertionProfiles() != null) {
            for (String name : scenario.assertionProfiles()) {
                expectations.addAll(profiles.find(name).orElseThrow().expectationsFor(new DeclaredChain(chain)));
            }
        }
        if (scenario.expectations() != null) {
            expectations.addAll(scenario.expectations());
        }
        return List.copyOf(expectations);
    }

    private String describe(Map<String, Organization> assignment) {
        return assignment.entrySet().stream()
                .map(entry -> String.format("%s -> %s", entry.getKey(), entry.getValue().id()))
                .collect(Collectors.joining(", "));
    }

    private void skip(ScenarioLocation location, String reason) {
        failures.add(new ScenarioLoadFailure(location.id(), location.describe(), reason));
        log.error("Scenario '{}' was skipped: {}", location.id(), reason);
    }
}
