package org.commonprovenanceframework.e2e.ingestion;

import org.commonprovenanceframework.e2e.ingestion.ChainIngestionService.IngestionOutcome;
import org.commonprovenanceframework.e2e.ingestion.ChainIngestionService.IngestionOutcome.Ingested;
import org.commonprovenanceframework.e2e.ingestion.ChainIngestionService.IngestionOutcome.Stopped;
import org.commonprovenanceframework.e2e.ingestion.client.OrgSimOperationException;
import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.ingestion.model.IngestionFailure;
import org.commonprovenanceframework.e2e.run.report.ScenarioOperation;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ChainIngestionServiceTest {

    private final ControllerRegistrar registrar = mock(ControllerRegistrar.class);
    private final ComponentFinalizer finalizer = mock(ComponentFinalizer.class);
    private final DescribedObjectRecorder recorder = mock(DescribedObjectRecorder.class);
    private final ChainIngestionService service = new ChainIngestionService(registrar, finalizer, recorder);

    private final ParsedScenario singleHead = ScenarioFixtures.parsedTestScenario("single-head", Map.of());
    private final ComponentBinding headBinding = binding("solo-head").build();

    @Test
    void ingest_everyOperationSucceeds_returnsTheBindings() {
        when(finalizer.finalizeComponent(any(), any(), any(), any())).thenReturn(headBinding);
        when(recorder.record(any(), any(), any())).thenReturn(List.of());

        IngestionOutcome outcome = service.ingest(singleHead);

        assertThat(outcome).isInstanceOf(Ingested.class);
        assertThat(outcome.bindings()).containsExactly(headBinding);
    }

    @Test
    void ingest_finalizationFails_stopsAtThatComponent() {
        when(finalizer.finalizeComponent(any(), any(), any(), any()))
                .thenThrow(new IllegalStateException("store refused the bundle"));

        IngestionOutcome outcome = service.ingest(singleHead);

        assertThat(outcome).isInstanceOfSatisfying(Stopped.class, stopped -> assertThat(stopped.failure())
                .extracting(IngestionFailure::operation, IngestionFailure::subject)
                .containsExactly(ScenarioOperation.FINALIZE_COMPONENT, "solo-head"));
        verifyNoInteractions(recorder);
    }

    @Test
    void ingest_orgSimRejectsTheFinalization_keepsTheSubmissionsItReported() {
        SubmissionDto rejectedSubmission = new SubmissionDto("solo-head-1a2b", "YWJj", 400, null);
        when(finalizer.finalizeComponent(any(), any(), any(), any())).thenThrow(
                new OrgSimOperationException(502, "org-sim answered 502: rejected", List.of(rejectedSubmission)));

        IngestionOutcome outcome = service.ingest(singleHead);

        assertThat(outcome).isInstanceOfSatisfying(Stopped.class, stopped ->
                assertThat(stopped.failure().submissions()).containsExactly(rejectedSubmission));
    }
}
