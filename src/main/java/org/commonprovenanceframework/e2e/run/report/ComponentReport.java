package org.commonprovenanceframework.e2e.run.report;

import java.util.List;

public record ComponentReport(
        String componentId,
        String controllerId,
        String bundleName,
        String bundleId,
        List<String> connectorIds,
        List<SubmissionReport> versions
) {
}
