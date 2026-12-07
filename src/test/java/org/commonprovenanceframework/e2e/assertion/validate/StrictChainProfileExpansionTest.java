package org.commonprovenanceframework.e2e.assertion.validate;

import org.commonprovenanceframework.e2e.assertion.BoundExpectationFactory;
import org.commonprovenanceframework.e2e.assertion.DeclaredChain;
import org.commonprovenanceframework.e2e.profile.strict.StrictChainProfile;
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

class StrictChainProfileExpansionTest {

    private final StrictChainProfile profile = new StrictChainProfile(new BoundExpectationFactory(new ObjectMapper()));

    private final Scenario threePartyChain = ScenarioFixtures.testScenario("three-party-chain");
    private final DeclaredChain chain = new DeclaredChain(
            ProvenanceChainGraph.of(threePartyChain.ingestion().components()));

    @Test
    void expectationsFor_threePartyChain_generatesOneServedAsSubmittedCheckPerVersion() {
        List<ExpectationSpec> expectations = profile.expectationsFor(chain);

        assertThat(expectations)
                .filteredOn(expectation -> expectation.type().equals("storage.servedAsSubmitted"))
                .extracting(ExpectationSpec::name)
                .containsExactly(
                        "sample-acquisition-1-v1", "sample-acquisition-1-v2", "sample-acquisition-1-v3",
                        "sample-acquisition-2-v1", "sample-acquisition-2-v2", "sample-acquisition-2-v3",
                        "sample-processing-1-v1", "sample-processing-1-v2", "sample-processing-1-v3",
                        "sample-processing-1-v4",
                        "sample-processing-2-v1", "sample-processing-2-v2",
                        "preprocessing-training-v1", "preprocessing-training-v2", "preprocessing-training-v3",
                        "preprocessing-training-v4",
                        "ai-training-v1");
    }

    @Test
    void expectationsFor_threePartyChain_generatesOneServiceCheckPerDeclaredLink() {
        List<ExpectationSpec> expectations = profile.expectationsFor(chain);

        assertThat(expectations)
                .filteredOn(expectation -> expectation.type().equals("chain.forwardLinkServiceResolves"))
                .extracting(ExpectationSpec::name, ExpectationSpec::arguments)
                .containsExactly(
                        tuple("sample-processing-1-from-sample-acquisition-1",
                                Map.of("component", "sample-processing-1", "precursor", "sample-acquisition-1")),
                        tuple("sample-processing-2-from-sample-acquisition-2",
                                Map.of("component", "sample-processing-2", "precursor", "sample-acquisition-2")),
                        tuple("preprocessing-training-from-sample-processing-1",
                                Map.of("component", "preprocessing-training", "precursor", "sample-processing-1")),
                        tuple("preprocessing-training-from-sample-processing-2",
                                Map.of("component", "preprocessing-training", "precursor", "sample-processing-2")),
                        tuple("ai-training-from-preprocessing-training",
                                Map.of("component", "ai-training", "precursor", "preprocessing-training")));
    }
}
