package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.AssertionResult;
import org.commonprovenanceframework.e2e.assertion.validate.ExpectationBinder;
import org.commonprovenanceframework.e2e.ingestion.ChainIngestionService.IngestionOutcome;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class AssertionEvaluator {

    private final AssertionRegistry registry;
    private final ExpectationBinder binder;

    public List<AssertionResult> evaluate(ParsedScenario parsed, IngestionOutcome ingestion) {
        AssertionContext context = new AssertionContext(parsed.scenario(), parsed.chain(), ingestion.bindings());
        return parsed.expectations().stream()
                .map(expectation -> evaluate(expectation, context))
                .toList();
    }

    public List<AssertionResult> skipAll(ParsedScenario parsed, String reason) {
        AssertionOutcome skipped = AssertionOutcome.skipped(reason);
        return parsed.expectations().stream()
                .map(expectation -> result(expectation, skipped))
                .toList();
    }

    private AssertionResult evaluate(ExpectationSpec expectation, AssertionContext context) {
        try {
            Assertion<?> assertion = registry.find(expectation.type()).orElseThrow();
            Object arguments = binder.bind(expectation.arguments(), assertion.argumentType());
            return result(expectation, invoke(assertion, arguments, context));
        } catch (RuntimeException e) {
            return result(expectation, AssertionOutcome.failed(
                    String.format("assertion '%s' to complete", expectation.type()),
                    "it failed with an error",
                    e.getMessage()));
        }
    }

    @SuppressWarnings("unchecked")
    private AssertionOutcome invoke(Assertion<?> assertion, Object arguments, AssertionContext context) {
        return ((Assertion<Object>) assertion).assertThat(arguments, context);
    }

    private AssertionResult result(ExpectationSpec expectation, AssertionOutcome outcome) {
        return new AssertionResult(expectation.name(), expectation.type(), outcome);
    }
}
