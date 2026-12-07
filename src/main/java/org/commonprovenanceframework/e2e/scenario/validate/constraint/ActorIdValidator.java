package org.commonprovenanceframework.e2e.scenario.validate.constraint;

import org.commonprovenanceframework.e2e.scenario.validate.model.DeclaredIdentifiers;

import java.util.Set;

public class ActorIdValidator extends DeclaredIdentifierValidator<ActorId> {

    @Override
    protected Set<String> declaredIn(DeclaredIdentifiers declared) {
        return declared.actors();
    }
}
