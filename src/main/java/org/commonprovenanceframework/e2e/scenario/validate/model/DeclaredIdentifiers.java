package org.commonprovenanceframework.e2e.scenario.validate.model;

import org.commonprovenanceframework.e2e.scenario.model.Actor;
import org.commonprovenanceframework.e2e.scenario.model.ComponentSpec;
import org.commonprovenanceframework.e2e.scenario.model.Ingestion;
import org.commonprovenanceframework.e2e.scenario.model.ProvenanceController;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public record DeclaredIdentifiers(
        Set<String> controllers,
        Set<String> actors,
        Set<String> components
) {

    public static DeclaredIdentifiers of(Scenario scenario) {
        Ingestion ingestion = scenario.ingestion();
        return new DeclaredIdentifiers(
                idsOf(scenario.provenanceControllers(), ProvenanceController::id),
                idsOf(scenario.actors(), Actor::id),
                idsOf(ingestion == null ? null : ingestion.components(), ComponentSpec::id));
    }

    private static <T> Set<String> idsOf(List<T> declared, Function<T, String> id) {
        return declared == null
                ? Set.of()
                : declared.stream().map(id).filter(Objects::nonNull).collect(Collectors.toUnmodifiableSet());
    }
}
