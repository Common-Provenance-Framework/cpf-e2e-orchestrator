package org.commonprovenanceframework.e2e.ingestion;

import org.commonprovenanceframework.e2e.common.Failures;
import org.commonprovenanceframework.e2e.ingestion.client.OrgSimOperationException;
import org.commonprovenanceframework.e2e.ingestion.client.dto.SubmissionDto;
import org.commonprovenanceframework.e2e.run.report.ScenarioOperation;
import org.commonprovenanceframework.e2e.scenario.chain.ProvenanceChainGraph;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.scenario.model.ComponentSpec;
import org.commonprovenanceframework.e2e.scenario.model.ProvenanceController;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.ingestion.model.IngestionFailure;
import org.commonprovenanceframework.e2e.ingestion.model.RunScope;
import org.commonprovenanceframework.e2e.ingestion.model.SkippedDescribedObject;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChainIngestionService {

    private final ControllerRegistrar registrar;
    private final ComponentFinalizer finalizer;
    private final DescribedObjectRecorder recorder;

    /**
     * The result of ingesting one scenario. Code that uses it must handle every variant.
     */
    public sealed interface IngestionOutcome {

        /**
         * @return the identifier added to every controller and bundle name of this run
         */
        String runId();

        /**
         * @return the components finalized so far, in ingestion order
         */
        List<ComponentBinding> bindings();

        /**
         * @return the described objects that the generator cannot document yet
         */
        List<SkippedDescribedObject> skipped();

        /**
         * @param componentId the component as the scenario names it
         * @return the binding of the component, empty when it was not finalized
         */
        default Optional<ComponentBinding> binding(String componentId) {
            return bindings().stream()
                    .filter(binding -> binding.componentId().equals(componentId))
                    .findFirst();
        }

        /**
         * Every component of the chain was finalized and stored.
         */
        record Ingested(
                String runId,
                List<ComponentBinding> bindings,
                List<SkippedDescribedObject> skipped
        ) implements IngestionOutcome {
        }

        /**
         * Ingestion stopped at the first failure. The chain is not complete, and its bindings cover only what
         * was stored before the failure.
         */
        record Stopped(
                String runId,
                List<ComponentBinding> bindings,
                List<SkippedDescribedObject> skipped,
                IngestionFailure failure
        ) implements IngestionOutcome {
        }
    }

    public IngestionOutcome ingest(ParsedScenario parsed) {
        Scenario scenario = parsed.scenario();
        RunScope scope = RunScope.create();
        ProvenanceChainGraph graph = parsed.chain();

        Map<String, ComponentBinding> bindings = new LinkedHashMap<>();
        List<SkippedDescribedObject> skipped = new ArrayList<>();

        log.info("Ingesting scenario '{}' as run '{}'", parsed.id(), scope.runId());

        for (ProvenanceController controller : scenario.provenanceControllers()) {
            try {
                registrar.register(controller, parsed, scope);
            } catch (RuntimeException e) {
                return stopped(scope, bindings, skipped, ScenarioOperation.REGISTER_CONTROLLER,
                        controller.id(), String.format("controller '%s' registered with org-sim", controller.id()), e);
            }
        }

        for (String componentId : graph.order()) {
            ComponentSpec component = componentOf(scenario, componentId);
            try {
                bindings.put(componentId, finalizer.finalizeComponent(component, graph, scope, bindings));
            } catch (RuntimeException e) {
                return stopped(scope, bindings, skipped, ScenarioOperation.FINALIZE_COMPONENT,
                        componentId, String.format("component '%s' finalized and stored by org-sim", componentId), e);
            }
            try {
                skipped.addAll(recorder.record(component, scope, bindings));
            } catch (RuntimeException e) {
                return stopped(scope, bindings, skipped, ScenarioOperation.ADD_DESCRIBED_OBJECT,
                        componentId, String.format("described objects of component '%s' added by org-sim", componentId), e);
            }
        }

        log.info("Ingested scenario '{}' as run '{}': {} component(s)", parsed.id(), scope.runId(), bindings.size());
        return new IngestionOutcome.Ingested(
                scope.runId(), List.copyOf(bindings.values()), List.copyOf(skipped));
    }

    private IngestionOutcome stopped(
            RunScope scope,
            Map<String, ComponentBinding> bindings,
            List<SkippedDescribedObject> skipped,
            ScenarioOperation operation,
            String subject,
            String expected,
            RuntimeException cause
    ) {
        IngestionFailure failure = new IngestionFailure(operation, subject, expected, Failures.rootMessageOf(cause),
                submissionsOf(cause));
        log.error("Ingestion of run '{}' stopped at {} of '{}': {}", scope.runId(), operation, subject, failure.actual());
        return new IngestionOutcome.Stopped(
                scope.runId(), List.copyOf(bindings.values()), List.copyOf(skipped), failure);
    }

    private ComponentSpec componentOf(Scenario scenario, String componentId) {
        return scenario.ingestion().components().stream()
                .filter(component -> componentId.equals(component.id()))
                .findFirst()
                .orElseThrow();
    }

    private List<SubmissionDto> submissionsOf(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof OrgSimOperationException orgSim) {
                return orgSim.submissions();
            }
            current = current.getCause() == current ? null : current.getCause();
        }
        return List.of();
    }
}
