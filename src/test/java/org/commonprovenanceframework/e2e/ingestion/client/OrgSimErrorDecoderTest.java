package org.commonprovenanceframework.e2e.ingestion.client;

import static org.assertj.core.api.Assertions.assertThat;

import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import feign.Request;
import feign.Response;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class OrgSimErrorDecoderTest {

    private final ObjectMapper mapper = JsonMapper.builder().build();

    private final OrgSimErrorDecoder decoder = new OrgSimErrorDecoder(mapper);

    @Test
    void decode_errorAnswerListingSubmissions_keepsTheStatusAndEverySubmission() {
        String storeTarget = "http://store-a:8080/api/v1/organizations/org-a/documents";
        String body = """
                {"timestamp":"2026-10-24T10:00:00Z","status":502,"error":"Bad Gateway",\
                "message":"Generator 'link-bundle' failed: rejected","submissions":[\
                {"sequence":1,"organizationId":"org-a","target":"%1$s","bundleId":"recv","graph":"eyJhIjoxfQ==",\
                "graphFormat":"JSON","signature":"sig-1","status":201,"responseBody":"{\\"id\\":\\"recv\\"}","transportError":null},\
                {"sequence":2,"organizationId":"org-a","target":"%1$s","bundleId":"a-0-v2","graph":"eyJiIjoyfQ==",\
                "graphFormat":"JSON","signature":"sig-2","status":400,"responseBody":"{\\"error\\":\\"rejected\\"}","transportError":null}]}\
                """.formatted(storeTarget);
        Response response = errorResponse(502, body);

        Exception decoded = decoder.decode("OrgSimClient#link", response);

        assertThat(decoded).isInstanceOfSatisfying(OrgSimOperationException.class, exception -> {
            assertThat(exception.status()).isEqualTo(502);
            assertThat(exception.submissions()).containsExactly(
                    new SubmissionDto("recv", "eyJhIjoxfQ==", 201, null),
                    new SubmissionDto("a-0-v2", "eyJiIjoyfQ==", 400, null));
        });
    }

    @Test
    void decode_bodyThatIsNotJson_keepsTheStatusWithoutSubmissions() {
        Response response = errorResponse(404, "no healthy upstream");

        Exception decoded = decoder.decode("OrgSimClient#link", response);

        assertThat(decoded).isInstanceOfSatisfying(OrgSimOperationException.class, exception -> {
            assertThat(exception.status()).isEqualTo(404);
            assertThat(exception.submissions()).isEmpty();
        });
    }

    private static Response errorResponse(int status, String body) {
        return Response.builder().status(status).reason("error").request(linkRequest())
                .headers(Map.<String, Collection<String>>of())
                .body(body, StandardCharsets.UTF_8)
                .build();
    }

    private static Request linkRequest() {
        return Request.create(Request.HttpMethod.POST, "http://org-sim/api/v1/organizations/org-a/bundles/link",
                Map.<String, Collection<String>>of(), null, StandardCharsets.UTF_8, null);
    }
}
