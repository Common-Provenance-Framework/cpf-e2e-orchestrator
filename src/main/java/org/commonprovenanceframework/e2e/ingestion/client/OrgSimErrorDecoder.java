package org.commonprovenanceframework.e2e.ingestion.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import feign.Response;
import feign.Util;
import feign.codec.ErrorDecoder;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

public class OrgSimErrorDecoder implements ErrorDecoder {

    private final ObjectMapper mapper;

    public OrgSimErrorDecoder(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        int status = response.status();
        String body = readBody(response);
        if (body == null || body.isBlank()) {
            return new OrgSimOperationException(status,
                    String.format("org-sim answered %d with an empty body.", status), List.of());
        }
        ErrorAnswer answer;
        try {
            answer = mapper.readValue(body, ErrorAnswer.class);
        } catch (JacksonException e) {
            return new OrgSimOperationException(status, String.format("org-sim answered %d: %s", status, body), List.of());
        }
        if (answer == null) {
            return new OrgSimOperationException(status, String.format("org-sim answered %d: %s", status, body), List.of());
        }
        String detail = answer.message() == null || answer.message().isBlank() ? "no message" : answer.message();
        List<SubmissionDto> submissions = answer.submissions() == null ? List.of() : answer.submissions();
        return new OrgSimOperationException(status, String.format("org-sim answered %d: %s", status, detail), submissions);
    }

    private static String readBody(Response response) {
        if (response.body() == null) {
            return null;
        }
        try (InputStream stream = response.body().asInputStream()) {
            return new String(Util.toByteArray(stream), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ErrorAnswer(String message, List<SubmissionDto> submissions) {
    }
}
