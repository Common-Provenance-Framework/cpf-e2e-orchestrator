package org.commonprovenanceframework.e2e.run;

import org.commonprovenanceframework.e2e.assertion.AssertionEvaluator;
import org.commonprovenanceframework.e2e.assertion.model.AssertionResult;
import org.commonprovenanceframework.e2e.ingestion.ChainIngestionService;
import org.commonprovenanceframework.e2e.ingestion.ChainIngestionService.IngestionOutcome;
import org.commonprovenanceframework.e2e.run.report.ScenarioReport;
import org.commonprovenanceframework.e2e.run.report.SuiteReport;
import org.commonprovenanceframework.e2e.run.report.Verdict;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.scenario.load.ScenarioCatalog;
import org.commonprovenanceframework.e2e.scenario.load.ScenarioDiscoveryProperties;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLoadFailure;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SuiteRunner {

    private final ScenarioCatalog catalog;
    private final ChainIngestionService ingestion;
    private final AssertionEvaluator assertions;
    private final ScenarioReportFactory reports;
    private final ScenarioDiscoveryProperties discovery;

    public SuiteReport run(String runId) {
        Instant startedAt = Instant.now();

        List<ScenarioReport> scenarios = new ArrayList<>();
        for (ParsedScenario parsed : catalog.all()) {
            if (Thread.currentThread().isInterrupted()) {
                throw new IllegalStateException(String.format("Suite run %s was stopped", runId));
            }
            IngestionOutcome outcome = ingestion.ingest(parsed);
            List<AssertionResult> results = switch (outcome) {
                case IngestionOutcome.Ingested _ -> assertions.evaluate(parsed, outcome);
                case IngestionOutcome.Stopped stopped -> assertions.skipAll(parsed, String.format(
                        "Not run because %s of '%s' failed and ingestion stopped.",
                        stopped.failure().operation(), stopped.failure().subject()));
            };
            scenarios.add(reports.reportOf(parsed, outcome, results));
        }

        for (ScenarioLoadFailure failure : catalog.failures()) {
            scenarios.add(reports.reportOf(failure));
        }

        if (catalog.all().isEmpty()) {
            String reason = String.format("No scenario was loaded from %s", discovery.root());
            return new SuiteReport(runId, startedAt, Instant.now(), Verdict.FAILED, reason, scenarios);
        }
        Verdict verdict = Verdict.aggregate(scenarios.stream().map(ScenarioReport::verdict).toList());
        return new SuiteReport(runId, startedAt, Instant.now(), verdict, null, scenarios);
    }
}
