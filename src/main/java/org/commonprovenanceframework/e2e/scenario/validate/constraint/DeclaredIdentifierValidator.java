package org.commonprovenanceframework.e2e.scenario.validate.constraint;

import org.commonprovenanceframework.e2e.scenario.validate.model.DeclaredIdentifiers;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.hibernate.validator.constraintvalidation.HibernateConstraintValidatorContext;

import java.lang.annotation.Annotation;
import java.util.Set;

public abstract class DeclaredIdentifierValidator<A extends Annotation> implements ConstraintValidator<A, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        DeclaredIdentifiers declared = context.unwrap(HibernateConstraintValidatorContext.class)
                .getConstraintValidatorPayload(DeclaredIdentifiers.class);
        return declared != null && declaredIn(declared).contains(value);
    }

    protected abstract Set<String> declaredIn(DeclaredIdentifiers declared);
}
