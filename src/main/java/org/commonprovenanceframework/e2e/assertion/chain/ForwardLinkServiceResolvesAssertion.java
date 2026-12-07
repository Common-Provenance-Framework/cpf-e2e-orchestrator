package org.commonprovenanceframework.e2e.assertion.chain;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.LinkedConnectorLookup;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.SubmittedComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.ConnectorLookup;
import org.commonprovenanceframework.e2e.assertion.model.SubmissionLookup;
import org.commonprovenanceframework.e2e.store.ProvenanceStoreReader;
import org.commonprovenanceframework.e2e.store.UnreadableComponentException;
import org.commonprovenanceframework.e2e.store.model.ConnectorAttribute;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import lombok.RequiredArgsConstructor;

import java.util.Objects;
import java.util.Optional;

/**
 * Checks that the service named by the forward link serves the receiver's component. The request goes to the
 * service address followed by the identifier of the receiver. The answer is compared with the identifier that
 * the receiver was submitted under. The check never skips.
 */
@ProvenanceAssertion("chain.forwardLinkServiceResolves")
@RequiredArgsConstructor
public class ForwardLinkServiceResolvesAssertion implements Assertion<ForwardLinkAssertion.Arguments> {

    private final LinkedConnectorLookup connectors;
    private final SubmittedComponentLookup submissions;
    private final ProvenanceStoreReader store;

    @Override
    public Class<ForwardLinkAssertion.Arguments> argumentType() {
        return ForwardLinkAssertion.Arguments.class;
    }

    @Override
    public AssertionOutcome assertThat(ForwardLinkAssertion.Arguments arguments, AssertionContext context) {
        return switch (connectors.forwardLink(arguments.component(), arguments.precursor(), context)) {
            case ConnectorLookup.Unavailable unavailable -> unavailable.outcome();
            case ConnectorLookup.Found found -> evaluate(arguments, found, context);
        };
    }

    private AssertionOutcome evaluate(ForwardLinkAssertion.Arguments arguments, ConnectorLookup.Found found,
            AssertionContext context) {
        String linkId = found.connector().id();
        Optional<String> service = found.connector().value(ConnectorAttribute.PROVENANCE_SERVICE_URI);
        if (service.isEmpty()) {
            return AssertionOutcome.failed(String.format("forward link '%s' naming a provenanceServiceUri", linkId),
                    "no provenanceServiceUri",
                    "The forward link names no service from which the receiver's component can be requested.");
        }
        String bundleId = found.referenced().bundleId();
        return switch (submissions.identifiedVersion(arguments.component(), bundleId,
                "compare the served component with", context)) {
            case SubmissionLookup.Unavailable unavailable -> unavailable.outcome();
            case SubmissionLookup.Found submission ->
                    request(service.get(), linkId, bundleId, submission.component().bundleUri());
        };
    }

    private AssertionOutcome request(String service, String linkId, String bundleId, String submittedIdentifier) {
        String address = String.format("%s%s", service, bundleId);
        String expected = String.format("the service '%s' named by forward link '%s' serving component '%s' at '%s'",
                service, linkId, submittedIdentifier, address);

        Optional<StoredComponent> answered;
        try {
            answered = store.readComponentAt(address);
        } catch (UnreadableComponentException exception) {
            return AssertionOutcome.failed(expected,
                    String.format("a graph that cannot be read: %s", exception.reason()),
                    "The service named by the forward link answered with a graph that could not be read.");
        }
        if (answered.isEmpty()) {
            return AssertionOutcome.failed(expected, String.format("no component served at '%s'", address), """
                    The service named by the forward link does not serve the receiver's component \
                    when requested by its identifier.""");
        }
        String answeredIdentifier = answered.get().bundleUri();
        if (submittedIdentifier.equals(answeredIdentifier)) {
            return AssertionOutcome.passed(expected);
        }
        return AssertionOutcome.failed(expected,
                String.format("component '%s'", Objects.requireNonNullElse(answeredIdentifier, "none")), """
                        The service named by the forward link serves a different component than the receiver's \
                        when requested by its identifier.""");
    }
}
