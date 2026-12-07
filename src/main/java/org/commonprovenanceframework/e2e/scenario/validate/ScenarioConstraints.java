package org.commonprovenanceframework.e2e.scenario.validate;

import org.commonprovenanceframework.e2e.scenario.validate.model.DeclaredIdentifiers;
import org.commonprovenanceframework.e2e.scenario.validate.model.ScenarioViolation;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import lombok.RequiredArgsConstructor;
import org.hibernate.validator.HibernateValidatorFactory;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ScenarioConstraints {

    private final ValidatorFactory factory;

    public List<ScenarioViolation> validate(Object target, DeclaredIdentifiers declared, String path) {
        return validatorFor(declared).validate(target).stream()
                .map(violation -> new ScenarioViolation(pathOf(path, violation), violation.getMessage()))
                .sorted(Comparator.comparing(ScenarioViolation::path))
                .toList();
    }

    private Validator validatorFor(DeclaredIdentifiers declared) {
        return factory.unwrap(HibernateValidatorFactory.class)
                .usingContext()
                .constraintValidatorPayload(declared)
                .getValidator();
    }

    private String pathOf(String path, ConstraintViolation<?> violation) {
        String property = violation.getPropertyPath().toString();
        if (path.isBlank()) {
            return property;
        }
        return property.isBlank() ? path : String.format("%s.%s", path, property);
    }
}
