package org.commonprovenanceframework.e2e.run;

import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.AssertionResult;
import org.commonprovenanceframework.e2e.ingestion.ChainIngestionService.IngestionOutcome;
import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.ingestion.model.IngestionFailure;
import org.commonprovenanceframework.e2e.run.report.AssertionReport;
import org.commonprovenanceframework.e2e.run.report.AssertionStatus;
import org.commonprovenanceframework.e2e.run.report.ComponentReport;
import org.commonprovenanceframework.e2e.run.report.ScenarioFailure;
import org.commonprovenanceframework.e2e.run.report.ScenarioOperation;
import org.commonprovenanceframework.e2e.run.report.ScenarioReport;
import org.commonprovenanceframework.e2e.run.report.SubmissionReport;
import org.commonprovenanceframework.e2e.run.report.Verdict;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLoadFailure;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

@Component
public class ScenarioReportFactory {

    private static final String STOPPED_REASON = "The operation did not complete, so ingestion stopped.";
    private static final String LOAD_EXPECTED = "scenario descriptor parsed and valid";
    private static final String LOAD_REASON = "The scenario could not be loaded, so it was not ingested or checked.";

    public ScenarioReport reportOf(
            ParsedScenario parsed,
            IngestionOutcome outcome,
            List<AssertionResult> results
    ) {
        List<AssertionReport> assertions = results.stream().map(this::assertionOf).toList();
        String name = parsed.scenario().metadata().name();

        return switch (outcome) {
            case IngestionOutcome.Ingested ingested -> new ScenarioReport(
                    parsed.id(), name, verdictOf(assertions), ingested.runId(),
                    componentsOf(ingested), ingested.skipped(), assertions, null);
            case IngestionOutcome.Stopped stopped -> new ScenarioReport(
                    parsed.id(), name, Verdict.FAILED, stopped.runId(),
                    componentsOf(stopped), stopped.skipped(), assertions, failureOf(stopped.failure()));
        };
    }

    public ScenarioReport reportOf(ScenarioLoadFailure failure) {
        return new ScenarioReport(failure.id(), null, Verdict.FAILED, null, List.of(), List.of(), List.of(),
                new ScenarioFailure(ScenarioOperation.LOAD, failure.source(), LOAD_EXPECTED, failure.message(),
                        LOAD_REASON));
    }

    private ScenarioFailure failureOf(IngestionFailure failure) {
        return new ScenarioFailure(
                failure.operation(), failure.subject(), failure.expected(), failure.actual(), STOPPED_REASON,
                failure.submissions().stream().map(submission -> submissionOf(submission.bundleId(), submission))
                        .toList());
    }

    private Verdict verdictOf(List<AssertionReport> assertions) {
        return Verdict.aggregate(assertions.stream().map(a -> verdictOf(a.status())).toList());
    }

    private Verdict verdictOf(AssertionStatus status) {
        return switch (status) {
            case PASSED -> Verdict.PASSED;
            case FAILED -> Verdict.FAILED;
            case SKIPPED -> Verdict.SKIPPED;
        };
    }

    private AssertionReport assertionOf(AssertionResult result) {
        return switch (result.outcome()) {
            case AssertionOutcome.Passed passed -> new AssertionReport(
                    result.name(), result.type(), AssertionStatus.PASSED, passed.expected(), passed.expected(), null);
            case AssertionOutcome.Failed failed -> new AssertionReport(
                    result.name(), result.type(), AssertionStatus.FAILED,
                    failed.expected(), failed.actual(), failed.reason());
            case AssertionOutcome.Skipped skipped -> new AssertionReport(
                    result.name(), result.type(), AssertionStatus.SKIPPED, null, null, skipped.reason());
        };
    }

    private List<ComponentReport> componentsOf(IngestionOutcome outcome) {
        return outcome.bindings().stream().map(this::componentOf).toList();
    }

    private ComponentReport componentOf(ComponentBinding binding) {
        return new ComponentReport(
                binding.componentId(),
                binding.controllerId(),
                binding.bundleName(),
                binding.bundleId(),
                binding.connectorIds(),
                binding.versionIds().stream().map(versionId -> submissionOf(versionId, binding)).toList());
    }

    private SubmissionReport submissionOf(String versionId, ComponentBinding binding) {
        SubmissionDto submission = binding.submissions().get(versionId);
        if (submission == null) {
            return new SubmissionReport(versionId, SubmissionReport.Outcome.SUBMISSION_NOT_RECORDED, null, null, null);
        }
        return submissionOf(versionId, submission);
    }

    private SubmissionReport submissionOf(String versionId, SubmissionDto submission) {
        SubmissionReport.Outcome outcome = submission.transportError() != null
                ? SubmissionReport.Outcome.STORE_GAVE_NO_ANSWER
                : submission.status() != null
                        ? SubmissionReport.Outcome.STORE_ANSWERED
                        : SubmissionReport.Outcome.OUTCOME_NOT_RECORDED;
        Integer storeStatus = outcome == SubmissionReport.Outcome.STORE_ANSWERED ? submission.status() : null;
        Optional<byte[]> bytes = decoded(submission.graph());
        Optional<String> sha256 = bytes.flatMap(this::sha256Of);
        return new SubmissionReport(versionId, outcome, storeStatus, sha256.orElse(null),
                sha256.flatMap(digest -> bytes.map(decoded -> decoded.length)).orElse(null));
    }

    private Optional<byte[]> decoded(String graph) {
        if (graph == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(Base64.getDecoder().decode(graph));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Optional<String> sha256Of(byte[] bytes) {
        try {
            return Optional.of(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
        } catch (NoSuchAlgorithmException e) {
            return Optional.empty();
        }
    }
}
