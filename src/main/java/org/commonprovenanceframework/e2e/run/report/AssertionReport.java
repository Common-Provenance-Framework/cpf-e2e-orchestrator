package org.commonprovenanceframework.e2e.run.report;

public record AssertionReport(
        String name,
        String type,
        AssertionStatus status,
        String expected,
        String actual,
        String reason
) {
}
