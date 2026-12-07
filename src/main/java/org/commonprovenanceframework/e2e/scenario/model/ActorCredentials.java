package org.commonprovenanceframework.e2e.scenario.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * The client certificate that an actor uses to sign finalized provenance components.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "mode")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ActorCredentials.Issued.class, name = "issued"),
        @JsonSubTypes.Type(value = ActorCredentials.Supplied.class, name = "supplied")
})
public sealed interface ActorCredentials {

    /**
     * A client certificate that org-sim issues for the actor, signed by the own issuer of org-sim. The
     * scenario supplies nothing.
     */
    record Issued() implements ActorCredentials {
    }

    /**
     * A client certificate that the orchestrator supplies and sends as it is. Every path is relative to the
     * scenario folder.
     *
     * @param certificate the client certificate
     * @param key         the private key of the client certificate
     * @param chain       the intermediate certificates that connect the client certificate to a root that the
     *                    trusted party trusts, starting with its issuer
     */
    record Supplied(@NotBlank String certificate, @NotBlank String key, @NotEmpty List<@NotBlank String> chain)
            implements ActorCredentials {
    }
}
