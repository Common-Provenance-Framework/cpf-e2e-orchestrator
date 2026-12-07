package org.commonprovenanceframework.e2e.profile;

import org.springframework.stereotype.Component;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class as an {@link AssertionProfile} and gives the name that scenarios use to list it. The
 * annotation is also a Spring component, so Spring creates the profile with the services it needs.
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Component
public @interface ProvenanceAssertionProfile {

    /**
     * @return the name that a scenario writes under assertionProfiles. It must be unique in the registry.
     */
    String value();
}