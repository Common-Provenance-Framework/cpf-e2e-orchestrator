package org.commonprovenanceframework.e2e.ingestion;

import org.commonprovenanceframework.e2e.ingestion.client.OrgSimClient;
import org.commonprovenanceframework.e2e.ingestion.client.OrgSimOperationException;
import org.commonprovenanceframework.e2e.ingestion.client.dto.PopulateBundleRequest;
import org.commonprovenanceframework.e2e.ingestion.client.dto.PopulateBundleResponse;
import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.ingestion.model.RunScope;
import org.commonprovenanceframework.e2e.scenario.model.ComponentSpec;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DescribedObjectRecorderTest {

    private final OrgSimClient orgSim = mock(OrgSimClient.class);
    private final DescribedObjectRecorder recorder = new DescribedObjectRecorder(orgSim);
    private final RunScope scope = new RunScope("1a2b");
    private final Scenario threePartyChain = ScenarioFixtures.testScenario("three-party-chain");

    private final ComponentBinding acquisitionBinding = binding("sample-acquisition-1")
            .connectorIds("acquisition-connector")
            .build();
    private final ComponentBinding trainingBinding = binding("preprocessing-training")
            .connectorIds("training-connector")
            .build();

    @Test
    void record_onePatient_recordsTheVersionAndSubmissionOrgSimReturns() {
        Map<String, ComponentBinding> ingested = new HashMap<>(Map.of("sample-acquisition-1", acquisitionBinding));
        SubmissionDto newVersionSubmission = new SubmissionDto("storage:sample-acquisition-1-1a2b-v2", "{}", 201, null);
        when(orgSim.populate(any(), any())).thenReturn(
                new PopulateBundleResponse("sample-acquisition-1-1a2b-v2", List.of(newVersionSubmission)));

        recorder.record(component("sample-acquisition-1"), scope, ingested);

        ComponentBinding recorded = ingested.get("sample-acquisition-1");
        assertThat(recorded.versionIds()).containsExactly("sample-acquisition-1-1a2b", "sample-acquisition-1-1a2b-v2");
        assertThat(recorded.describedObjectIds()).containsExactly("sample-acquisition-1-Patient-1-1a2b");
        assertThat(recorded.submissions()).isEqualTo(Map.of("sample-acquisition-1-1a2b-v2", newVersionSubmission));
    }

    @Test
    void record_twoAnnotations_populatesTheSecondOnTheVersionTheFirstCreated() {
        Map<String, ComponentBinding> ingested = new HashMap<>(Map.of("preprocessing-training", trainingBinding));
        when(orgSim.populate(any(), any())).thenReturn(
                new PopulateBundleResponse("preprocessing-training-1a2b-v2", List.of()),
                new PopulateBundleResponse("preprocessing-training-1a2b-v3", List.of()));

        recorder.record(component("preprocessing-training"), scope, ingested);

        verify(orgSim).populate(trainingBinding.controllerId(), new PopulateBundleRequest("preprocessing-training-1a2b",
                "training-connector", "Annotation", 1, "preprocessing-training-Annotation-1-1a2b"));
        verify(orgSim).populate(trainingBinding.controllerId(), new PopulateBundleRequest(
                "preprocessing-training-1a2b-v2", "training-connector", "Annotation", 1,
                "preprocessing-training-Annotation-2-1a2b"));
        assertThat(ingested.get("preprocessing-training").versionIds()).containsExactly(
                "preprocessing-training-1a2b", "preprocessing-training-1a2b-v2", "preprocessing-training-1a2b-v3");
    }

    @Test
    void record_orgSimRefusesTheSecondAnnotation_propagatesAndKeepsTheFirstVersion() {
        Map<String, ComponentBinding> ingested = new HashMap<>(Map.of("preprocessing-training", trainingBinding));
        OrgSimOperationException refusal = new OrgSimOperationException(502, "org-sim answered 502", List.of());
        when(orgSim.populate(any(), any()))
                .thenReturn(new PopulateBundleResponse("preprocessing-training-1a2b-v2", List.of()))
                .thenThrow(refusal);

        assertThatThrownBy(() -> recorder.record(component("preprocessing-training"), scope, ingested))
                .isSameAs(refusal);

        assertThat(ingested.get("preprocessing-training").versionIds())
                .containsExactly("preprocessing-training-1a2b", "preprocessing-training-1a2b-v2");
    }

    private ComponentSpec component(String componentId) {
        return threePartyChain.ingestion().components().stream()
                .filter(component -> component.id().equals(componentId))
                .findFirst()
                .orElseThrow();
    }
}
