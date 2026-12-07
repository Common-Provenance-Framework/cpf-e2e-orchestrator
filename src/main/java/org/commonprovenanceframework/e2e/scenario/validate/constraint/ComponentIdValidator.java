package org.commonprovenanceframework.e2e.scenario.validate.constraint;

import org.commonprovenanceframework.e2e.scenario.validate.model.DeclaredIdentifiers;

import java.util.Set;

public class ComponentIdValidator extends DeclaredIdentifierValidator<ComponentId> {

    @Override
    protected Set<String> declaredIn(DeclaredIdentifiers declared) {
        return declared.components();
    }
}
