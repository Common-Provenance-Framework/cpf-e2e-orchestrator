package org.commonprovenanceframework.e2e.assertion;

import org.springframework.stereotype.Component;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class as an {@link Assertion} and gives the type that scenarios use to name it. The annotation is
 * also a Spring component, so Spring creates the check with the services it needs.
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component
public @interface ProvenanceAssertion {

    /**
     * @return the type that a scenario uses to select this check. It must be unique in the registry.
     */
    String value();
}
