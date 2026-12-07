package org.commonprovenanceframework.e2e.scenario.validate.constraint;

import org.commonprovenanceframework.e2e.scenario.validate.model.DeclaredIdentifiers;

import java.util.Set;

public class ControllerIdValidator extends DeclaredIdentifierValidator<ControllerId> {

    @Override
    protected Set<String> declaredIn(DeclaredIdentifiers declared) {
        return declared.controllers();
    }
}
