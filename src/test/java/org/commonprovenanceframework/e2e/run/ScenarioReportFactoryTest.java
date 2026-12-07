package org.commonprovenanceframework.e2e.run;

import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.AssertionResult;
import org.commonprovenanceframework.e2e.ingestion.ChainIngestionService.IngestionOutcome;
import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.ingestion.model.IngestionFailure;
import org.commonprovenanceframework.e2e.run.report.ComponentReport;
import org.commonprovenanceframework.e2e.run.report.ScenarioFailure;
import org.commonprovenanceframework.e2e.run.report.ScenarioOperation;
import org.commonprovenanceframework.e2e.run.report.ScenarioReport;
import org.commonprovenanceframework.e2e.run.report.SubmissionReport;
import org.commonprovenanceframework.e2e.run.report.SubmissionReport.Outcome;
import org.commonprovenanceframework.e2e.run.report.Verdict;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.support.ScenarioFixtures;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;

class ScenarioReportFactoryTest {

    private static final String SHA256_OF_ABC = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
    private static final String SHA256_OF_HELLO = "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824";
    private static final AssertionResult PASSED_CHECK =
            new AssertionResult("passed-check", "storage.componentAvailable", AssertionOutcome.passed("stored"));
    private static final AssertionResult FAILED_CHECK = new AssertionResult("failed-check",
            "storage.componentAvailable", AssertionOutcome.failed("stored", "absent", "not stored"));
    private static final AssertionResult SKIPPED_CHECK =
            new AssertionResult("skipped-check", "storage.componentAvailable", AssertionOutcome.skipped("not needed"));

    private final ScenarioReportFactory factory = new ScenarioReportFactory();
    private final ParsedScenario singleHead = ScenarioFixtures.parsedTestScenario("single-head", Map.of());
    private final IngestionFailure headFinalizationFailure = new IngestionFailure(
            ScenarioOperation.FINALIZE_COMPONENT, "solo-head", "component finalized", "org-sim refused");

    @Test
    void reportOf_ingestedWithPassedAndSkippedChecks_passes() {
        ScenarioReport report = factory.reportOf(singleHead, ingestedWith(), List.of(PASSED_CHECK, SKIPPED_CHECK));

        assertThat(report.verdict()).isEqualTo(Verdict.PASSED);
    }

    @Test
    void reportOf_ingestedWithAFailedCheck_fails() {
        ScenarioReport report = factory.reportOf(singleHead, ingestedWith(), List.of(PASSED_CHECK, FAILED_CHECK));

        assertThat(report.verdict()).isEqualTo(Verdict.FAILED);
    }

    @Test
    void reportOf_ingestionStopped_failsAndKeepsTheFailedOperation() {
        IngestionOutcome stopped = new IngestionOutcome.Stopped("run-1", List.of(), List.of(), headFinalizationFailure);

        ScenarioReport report = factory.reportOf(singleHead, stopped, List.of(PASSED_CHECK));

        assertThat(report.verdict()).isEqualTo(Verdict.FAILED);
        assertThat(report.failure())
                .extracting(ScenarioFailure::operation, ScenarioFailure::subject)
                .containsExactly(ScenarioOperation.FINALIZE_COMPONENT, "solo-head");
    }

    @Test
    void reportOf_ingestionStoppedWithOrgSimSubmissions_reportsEachOnTheFailure() {
        SubmissionDto rejected = new SubmissionDto("storage:solo-head-1a2b", base64("abc"), 400, null);
        IngestionFailure failureWithSubmission = new IngestionFailure(ScenarioOperation.FINALIZE_COMPONENT,
                "solo-head", "component finalized", "org-sim answered 502", List.of(rejected));
        IngestionOutcome stopped = new IngestionOutcome.Stopped("run-1", List.of(), List.of(), failureWithSubmission);

        ScenarioReport report = factory.reportOf(singleHead, stopped, List.of());

        assertThat(report.failure().submissions()).containsExactly(
                new SubmissionReport("storage:solo-head-1a2b", Outcome.STORE_ANSWERED, 400, SHA256_OF_ABC, 3));
    }

    @Test
    void reportOf_componentWithTwoSubmittedVersions_reportsEachWithItsDigest() {
        ComponentBinding headBinding = binding("solo-head")
                .versionIds("solo-head-1a2b", "solo-head-1a2b-v2")
                .submission("solo-head-1a2b", submission(base64("abc")))
                .submission("solo-head-1a2b-v2", submission(base64("hello")))
                .build();

        ScenarioReport report = factory.reportOf(singleHead, ingestedWith(headBinding), List.of());

        assertThat(report.components()).singleElement().extracting(ComponentReport::versions).isEqualTo(List.of(
                new SubmissionReport("solo-head-1a2b", Outcome.STORE_ANSWERED, 201, SHA256_OF_ABC, 3),
                new SubmissionReport("solo-head-1a2b-v2", Outcome.STORE_ANSWERED, 201, SHA256_OF_HELLO, 5)));
    }

    @Test
    void reportOf_versionWithoutRecordedSubmission_reportsItAsNotRecorded() {
        ComponentBinding headBinding = binding("solo-head")
                .versionIds("solo-head-1a2b", "solo-head-1a2b-v2")
                .submission("solo-head-1a2b", submission(base64("abc")))
                .build();

        ScenarioReport report = factory.reportOf(singleHead, ingestedWith(headBinding), List.of());

        assertThat(report.components()).singleElement().extracting(ComponentReport::versions).isEqualTo(List.of(
                new SubmissionReport("solo-head-1a2b", Outcome.STORE_ANSWERED, 201, SHA256_OF_ABC, 3),
                new SubmissionReport("solo-head-1a2b-v2", Outcome.SUBMISSION_NOT_RECORDED, null, null, null)));
    }

    private static IngestionOutcome ingestedWith(ComponentBinding... bindings) {
        return new IngestionOutcome.Ingested("run-1", List.of(bindings), List.of());
    }

    private static SubmissionDto submission(String graph) {
        return new SubmissionDto("storage:solo-head-1a2b", graph, 201, null);
    }

    private static String base64(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }
}
