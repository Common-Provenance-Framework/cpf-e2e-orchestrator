package org.commonprovenanceframework.e2e.assertion.validate;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.AssertionRegistry;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;
import org.commonprovenanceframework.e2e.scenario.validate.ScenarioConstraints;
import org.commonprovenanceframework.e2e.scenario.validate.model.DeclaredIdentifiers;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

@Component
@RequiredArgsConstructor
public class ExpectationBinder {

    private final AssertionRegistry registry;
    private final ObjectMapper mapper;
    private final ScenarioConstraints constraints;

    public List<ScenarioViolation> check(String path, ExpectationSpec expectation, DeclaredIdentifiers declared) {
        Optional<Assertion<?>> assertion = registry.find(expectation.type());
        if (assertion.isEmpty()) {
            return List.of(new ScenarioViolation(
                    String.format("%s.type", path),
                    String.format(
                            "names no registered assertion; registered types are %s",
                            new TreeSet<>(registry.keys()))));
        }

        Object arguments;
        try {
            arguments = bind(expectation.arguments(), assertion.get().argumentType());
        } catch (RuntimeException e) {
            return List.of(new ScenarioViolation(
                    String.format("%s.arguments", path),
                    String.format("do not fit assertion '%s': %s", expectation.type(), describe(e))));
        }
        return constraints.validate(arguments, declared, String.format("%s.arguments", path));
    }

    public Object bind(Map<String, Object> arguments, Class<?> argumentType) {
        JsonNode declared = mapper.valueToTree(arguments == null ? Map.of() : arguments);
        return mapper.readerFor(argumentType)
                .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .readValue(declared);
    }

    private String describe(RuntimeException e) {
        return e instanceof DatabindException databind ? databind.getOriginalMessage() : e.getMessage();
    }
}
