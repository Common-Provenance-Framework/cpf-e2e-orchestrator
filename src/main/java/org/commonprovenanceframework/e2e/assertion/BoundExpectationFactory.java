package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.profile.ExpectationFactory;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class BoundExpectationFactory implements ExpectationFactory {

    private final ObjectMapper mapper;

    @Override
    @SuppressWarnings("unchecked")
    public ExpectationSpec of(String type, String name, Object arguments) {
        return new ExpectationSpec(type, name, null, mapper.convertValue(arguments, Map.class));
    }
}