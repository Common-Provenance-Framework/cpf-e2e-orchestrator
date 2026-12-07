package org.commonprovenanceframework.e2e.run;

import org.commonprovenanceframework.e2e.assertion.AssertionEvaluator;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.AssertionResult;
import org.commonprovenanceframework.e2e.ingestion.ChainIngestionService;
import org.commonprovenanceframework.e2e.ingestion.ChainIngestionService.IngestionOutcome;
import org.commonprovenanceframework.e2e.ingestion.model.IngestionFailure;
import org.commonprovenanceframework.e2e.run.report.ScenarioOperation;
import org.commonprovenanceframework.e2e.run.report.ScenarioReport;
import org.commonprovenanceframework.e2e.run.report.SuiteReport;
import org.commonprovenanceframework.e2e.run.report.Verdict;
import org.commonprovenanceframework.e2e.scenario.load.ScenarioCatalog;
import org.commonprovenanceframework.e2e.scenario.load.ScenarioDiscoveryProperties;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLoadFailure;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLocation;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SuiteRunnerTest {

    private final ScenarioCatalog catalog = mock(ScenarioCatalog.class);
    private final ChainIngestionService ingestion = mock(ChainIngestionService.class);
    private final AssertionEvaluator assertions = mock(AssertionEvaluator.class);
    private final SuiteRunner runner = new SuiteRunner(catalog, ingestion, assertions, new ScenarioReportFactory(),
            new ScenarioDiscoveryProperties("classpath*:scenarios/", "scenario.yaml"));

    @Test
    void run_passedAndSkippedScenarios_passes() {
        ParsedScenario first = scenarioWithId("first");
        ParsedScenario second = scenarioWithId("second");
        IngestionOutcome firstIngested = ingestedNothing("first");
        IngestionOutcome secondIngested = ingestedNothing("second");
        when(ingestion.ingest(first)).thenReturn(firstIngested);
        when(ingestion.ingest(second)).thenReturn(secondIngested);
        givenEvaluationAnswersOneCheck(first, firstIngested, AssertionOutcome.passed("component stored"));
        givenEvaluationAnswersOneCheck(second, secondIngested, AssertionOutcome.skipped("not applicable"));
        givenCatalogLoads(List.of(first, second), List.of());

        SuiteReport report = runner.run("run-1");

        assertThat(report.verdict()).isEqualTo(Verdict.PASSED);
        assertThat(report.scenarios()).hasSize(2);
    }

    @Test
    void run_noScenarioLoaded_failsWithoutIngesting() {
        givenCatalogLoads(List.of(), List.of());

        SuiteReport report = runner.run("run-1");

        assertThat(report.verdict()).isEqualTo(Verdict.FAILED);
        assertThat(report.scenarios()).isEmpty();
        verify(ingestion, never()).ingest(any());
    }

    @Test
    void run_scenarioFailsToLoad_reportsItFailedAndRunsTheOthers() {
        ParsedScenario first = scenarioWithId("first");
        IngestionOutcome firstIngested = ingestedNothing("first");
        when(ingestion.ingest(first)).thenReturn(firstIngested);
        givenEvaluationAnswersOneCheck(first, firstIngested, AssertionOutcome.passed("component stored"));
        ScenarioLoadFailure broken =
                new ScenarioLoadFailure("broken", "scenarios/broken/scenario.yaml", "unknown key 'x'");
        givenCatalogLoads(List.of(first), List.of(broken));

        SuiteReport report = runner.run("run-1");

        assertThat(report.verdict()).isEqualTo(Verdict.FAILED);
        assertThat(report.scenarios())
                .extracting(ScenarioReport::scenarioId, ScenarioReport::verdict)
                .containsExactly(tuple("first", Verdict.PASSED), tuple("broken", Verdict.FAILED));
        assertThat(report.scenarios().get(1).failure().operation()).isEqualTo(ScenarioOperation.LOAD);
        verify(ingestion, times(1)).ingest(any());
    }

    @Test
    void run_ingestionStops_skipsItsChecksAndEvaluatesTheNextScenario() {
        ParsedScenario stopped = scenarioWithId("first");
        ParsedScenario next = scenarioWithId("second");
        IngestionOutcome stoppedAtHead = new IngestionOutcome.Stopped("first", List.of(), List.of(),
                new IngestionFailure(ScenarioOperation.FINALIZE_COMPONENT, "solo-head", "component finalized",
                        "org-sim refused"));
        IngestionOutcome nextIngested = ingestedNothing("second");
        when(ingestion.ingest(stopped)).thenReturn(stoppedAtHead);
        when(ingestion.ingest(next)).thenReturn(nextIngested);
        when(assertions.skipAll(eq(stopped), anyString())).thenReturn(List.of(new AssertionResult("check",
                "storage.componentAvailable", AssertionOutcome.skipped("ingestion stopped"))));
        givenEvaluationAnswersOneCheck(next, nextIngested, AssertionOutcome.passed("component stored"));
        givenCatalogLoads(List.of(stopped, next), List.of());

        SuiteReport report = runner.run("run-1");

        assertThat(report.verdict()).isEqualTo(Verdict.FAILED);
        assertThat(report.scenarios())
                .extracting(ScenarioReport::scenarioId, ScenarioReport::verdict)
                .containsExactly(tuple("first", Verdict.FAILED), tuple("second", Verdict.PASSED));
        verify(assertions, never()).evaluate(stopped, stoppedAtHead);
        verify(assertions).evaluate(next, nextIngested);
    }

    private static ParsedScenario scenarioWithId(String scenarioId) {
        ParsedScenario singleHead = ScenarioFixtures.parsedTestScenario("single-head", Map.of());
        return new ParsedScenario(new ScenarioLocation(scenarioId, "test-scenarios/single-head",
                new ClassPathResource("test-scenarios/single-head/scenario.yaml")),
                singleHead.scenario(), singleHead.organizations(), singleHead.chain(), singleHead.expectations());
    }

    private static IngestionOutcome ingestedNothing(String runId) {
        return new IngestionOutcome.Ingested(runId, List.of(), List.of());
    }

    private void givenEvaluationAnswersOneCheck(ParsedScenario scenario, IngestionOutcome outcome,
            AssertionOutcome check) {
        when(assertions.evaluate(scenario, outcome))
                .thenReturn(List.of(new AssertionResult("check", "storage.componentAvailable", check)));
    }

    private void givenCatalogLoads(List<ParsedScenario> loaded, List<ScenarioLoadFailure> failures) {
        when(catalog.all()).thenReturn(loaded);
        when(catalog.failures()).thenReturn(failures);
    }
}
