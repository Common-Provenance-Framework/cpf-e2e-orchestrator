package org.commonprovenanceframework.e2e.ingestion.client;

import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import java.util.List;

public class OrgSimOperationException extends RuntimeException {

    private final int status;

    private final List<SubmissionDto> submissions;

    public OrgSimOperationException(int status, String message, List<SubmissionDto> submissions) {
        super(message);
        this.status = status;
        this.submissions = List.copyOf(submissions);
    }

    public int status() {
        return status;
    }

    public List<SubmissionDto> submissions() {
        return submissions;
    }
}
