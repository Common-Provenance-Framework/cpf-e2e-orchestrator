package org.commonprovenanceframework.e2e.assertion;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class AssertionRegistry extends AnnotatedRegistry<Assertion<?>, ProvenanceAssertion> {

    public AssertionRegistry(ObjectProvider<Assertion<?>> assertions) {
        super(assertions, "Assertion type", Assertion.class, ProvenanceAssertion.class, ProvenanceAssertion::value);
    }
}
