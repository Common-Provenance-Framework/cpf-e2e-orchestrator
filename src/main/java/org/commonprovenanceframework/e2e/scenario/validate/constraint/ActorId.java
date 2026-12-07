package org.commonprovenanceframework.e2e.scenario.validate.constraint;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Requires the value to name an actor that the scenario being validated declares.
 */
@Documented
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ActorIdValidator.class)
public @interface ActorId {

    String message() default "names no actor this scenario declares";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
