package org.commonprovenanceframework.e2e.run.report;

import org.commonprovenanceframework.e2e.ingestion.model.SkippedDescribedObject;

import java.util.List;

public record ScenarioReport(
        String scenarioId,
        String name,
        Verdict verdict,
        String ingestionRunId,
        List<ComponentReport> components,
        List<SkippedDescribedObject> skipped,
        List<AssertionReport> assertions,
        ScenarioFailure failure
) {
}
