package org.commonprovenanceframework.e2e.assertion.validate;

import org.commonprovenanceframework.e2e.assertion.BoundExpectationFactory;
import org.commonprovenanceframework.e2e.assertion.DeclaredChain;
import org.commonprovenanceframework.e2e.profile.nro.NonRepudiableOriginProfile;
import org.commonprovenanceframework.e2e.scenario.chain.ProvenanceChainGraph;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class NonRepudiableOriginProfileExpansionTest {

    @Test
    void expectationsFor_threePartyChain_generatesOneVersionEvidenceCheckPerComponent() {
        Scenario scenario = ScenarioFixtures.testScenario("three-party-chain");
        DeclaredChain chain = new DeclaredChain(ProvenanceChainGraph.of(scenario.ingestion().components()));
        NonRepudiableOriginProfile profile = new NonRepudiableOriginProfile(new BoundExpectationFactory(new ObjectMapper()));

        List<ExpectationSpec> expectations = profile.expectationsFor(chain);

        assertThat(expectations).filteredOn(expectation -> expectation.type().equals("nro.versionEvidence"))
                .extracting(ExpectationSpec::name, ExpectationSpec::arguments)
                .containsExactly(
                        tuple("sample-acquisition-1", Map.of("component", "sample-acquisition-1")),
                        tuple("sample-acquisition-2", Map.of("component", "sample-acquisition-2")),
                        tuple("sample-processing-1", Map.of("component", "sample-processing-1")),
                        tuple("sample-processing-2", Map.of("component", "sample-processing-2")),
                        tuple("preprocessing-training", Map.of("component", "preprocessing-training")),
                        tuple("ai-training", Map.of("component", "ai-training")));
    }
}
