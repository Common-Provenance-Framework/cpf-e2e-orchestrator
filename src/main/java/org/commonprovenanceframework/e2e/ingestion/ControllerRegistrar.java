package org.commonprovenanceframework.e2e.ingestion;

import org.commonprovenanceframework.e2e.ingestion.client.OrgSimClient;
import org.commonprovenanceframework.e2e.ingestion.client.dto.RegisterControllerRequest;
import org.commonprovenanceframework.e2e.organization.ControllerPlacements;
import org.commonprovenanceframework.e2e.organization.Organization;
import org.commonprovenanceframework.e2e.scenario.load.model.ParsedScenario;
import org.commonprovenanceframework.e2e.scenario.load.model.ScenarioLocation;
import org.commonprovenanceframework.e2e.scenario.model.Actor;
import org.commonprovenanceframework.e2e.scenario.model.ActorCredentials;
import org.commonprovenanceframework.e2e.scenario.model.ProvenanceController;
import org.commonprovenanceframework.e2e.scenario.model.Scenario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.commonprovenanceframework.e2e.ingestion.model.RunScope;

@Component
@RequiredArgsConstructor
public class ControllerRegistrar {

    private final OrgSimClient orgSim;
    private final ControllerPlacements placements;

    public void register(ProvenanceController controller, ParsedScenario parsed, RunScope scope) {
        String controllerId = scope.scoped(controller.id());
        Organization organization = parsed.organizations().get(controller.id());
        orgSim.register(requestFor(
                controllerId, organization, signingIdentityOf(controller, parsed.scenario()), parsed.location()));
        placements.place(controllerId, organization);
    }

    private RegisterControllerRequest requestFor(
            String controllerId, Organization organization, ActorCredentials credentials, ScenarioLocation location) {
        String storageBaseUrl = organization.storeUrl().toString();
        return switch (credentials) {
            case ActorCredentials.Issued issued -> new RegisterControllerRequest(
                    controllerId, storageBaseUrl, null, null, null);
            case ActorCredentials.Supplied supplied -> new RegisterControllerRequest(
                    controllerId, storageBaseUrl, contentsOf(location, supplied.chain()),
                    contentOf(location, supplied.certificate()), contentOf(location, supplied.key()));
        };
    }

    private List<String> contentsOf(ScenarioLocation location, List<String> paths) {
        return paths == null ? null : paths.stream().map(path -> contentOf(location, path)).toList();
    }

    private String contentOf(ScenarioLocation location, String path) {
        if (path == null) {
            return null;
        }
        try {
            return location.descriptor().createRelative(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(String.format("Cannot read %s of %s", path, location.describe()), e);
        }
    }

    /**
     * The credentials of the controller's actor. A controller whose actor declares none gets an issued
     * certificate.
     */
    private ActorCredentials signingIdentityOf(ProvenanceController controller, Scenario scenario) {
        List<Actor> actors = scenario.actors();
        return Optional.ofNullable(actors)
                .orElse(List.of())
                .stream()
                .filter(actor -> controller.id().equals(actor.controller()))
                .map(Actor::credentials)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseGet(ActorCredentials.Issued::new);
    }
}
