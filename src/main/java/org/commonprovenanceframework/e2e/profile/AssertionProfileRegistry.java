package org.commonprovenanceframework.e2e.profile;

import org.commonprovenanceframework.e2e.assertion.AnnotatedRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class AssertionProfileRegistry extends AnnotatedRegistry<AssertionProfile, ProvenanceAssertionProfile> {

    public AssertionProfileRegistry(ObjectProvider<AssertionProfile> profiles) {
        super(profiles, "Assertion profile", AssertionProfile.class, ProvenanceAssertionProfile.class,
                ProvenanceAssertionProfile::value);
    }
}
