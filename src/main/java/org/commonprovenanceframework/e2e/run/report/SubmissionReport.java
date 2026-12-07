package org.commonprovenanceframework.e2e.run.report;

public record SubmissionReport(
        String versionId,
        Outcome outcome,
        Integer storeStatus,
        String sha256,
        Integer sizeBytes
) {

    public enum Outcome {
        STORE_ANSWERED,
        STORE_GAVE_NO_ANSWER,
        OUTCOME_NOT_RECORDED,
        SUBMISSION_NOT_RECORDED
    }
}
