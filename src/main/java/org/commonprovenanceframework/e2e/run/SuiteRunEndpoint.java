package org.commonprovenanceframework.e2e.run;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.commonprovenanceframework.e2e.run.model.SuiteRun;
import org.commonprovenanceframework.e2e.run.model.SuiteRunState;
import org.commonprovenanceframework.e2e.run.report.AssertionStatus;

@RestController
@RequestMapping("/api/v1/suite")
@RequiredArgsConstructor
public class SuiteRunEndpoint {

    private final SuiteRunCoordinator coordinator;
    private final ObjectMapper objectMapper;

    @PostMapping(path = "/start", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RunAccepted> start(@RequestBody(required = false) String deployment) {
        // deployment == null is manual trigger (not by pipeline)
        SuiteRun run = coordinator.trigger(deployment);
        return ResponseEntity.accepted().body(new RunAccepted(run.id(), run.state(), run.triggeredAt()));
    }

    @GetMapping(path = "/status/{runId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RunStatus> status(
            @PathVariable UUID runId,
            @RequestParam(defaultValue = "false") boolean fullReport
    ) {
        return coordinator.status(runId)
                .map(run -> ResponseEntity.ok(statusOf(run, fullReport)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @GetMapping(path = "/runs", produces = MediaType.APPLICATION_JSON_VALUE)
    public RunPage runs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Page<RunSummary> runs = coordinator.runs(page, size)
                .map(run -> new RunSummary(run.id(), run.state(), run.triggeredAt(), run.startedAt(), run.finishedAt()));
        return new RunPage(runs.getContent(), runs.getNumber(), runs.getSize(), runs.getTotalElements(),
                runs.getTotalPages());
    }

    private RunStatus statusOf(SuiteRun run, boolean fullReport) {
        return new RunStatus(
                run.id(),
                run.state(),
                run.triggeredAt(),
                run.startedAt(),
                run.finishedAt(),
                run.deployment() == null ? null : objectMapper.readTree(run.deployment()),
                run.report() == null ? null : reportOf(run.report(), fullReport));
    }

    private JsonNode reportOf(String report, boolean fullReport) {
        JsonNode parsed = objectMapper.readTree(report);
        if (!fullReport) {
            parsed.path("scenarios").forEach(scenario -> {
                if (scenario.path("assertions") instanceof ArrayNode assertions) {
                    assertions.removeIf(assertion ->
                            AssertionStatus.PASSED.name().equals(assertion.path("status").asString()));
                }
            });
        }
        return parsed;
    }

    public record RunAccepted(UUID runId, SuiteRunState state, Instant triggeredAt) {
    }

    public record RunSummary(UUID runId, SuiteRunState state, Instant triggeredAt, Instant startedAt, Instant finishedAt) {
    }

    public record RunPage(List<RunSummary> runs, int page, int size, long totalElements, int totalPages) {
    }

    public record RunStatus(
            UUID runId,
            SuiteRunState state,
            Instant triggeredAt,
            Instant startedAt,
            Instant finishedAt,
            JsonNode deployment,
            JsonNode report
    ) {
    }
}
