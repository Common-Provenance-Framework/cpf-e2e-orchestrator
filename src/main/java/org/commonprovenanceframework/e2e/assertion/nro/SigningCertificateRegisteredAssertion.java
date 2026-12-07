package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;

import lombok.RequiredArgsConstructor;
import java.util.Optional;
import java.util.Set;

/**
 * Checks that the trusted party holds a certificate for the provenance controller. The copy of the component
 * that it keeps must be bound to one of the certificates of that controller. The check fails when ingestion
 * recorded no identifiers for the component, or when the certificates that the trusted party serves for the
 * controller cannot be read.
 */
@ProvenanceAssertion("nro.signingCertificateRegistered")
@RequiredArgsConstructor
public class SigningCertificateRegisteredAssertion implements Assertion<ComponentArguments> {

    private final NonRepudiationEvidenceReader evidence;

    @Override
    public Class<ComponentArguments> argumentType() {
        return ComponentArguments.class;
    }

    @Override
    public AssertionOutcome assertThat(ComponentArguments arguments, AssertionContext context) {
        Optional<ComponentBinding> binding = context.binding(arguments.component());
        if (binding.isEmpty()) {
            return StoredComponentLookup.missingBinding(arguments.component());
        }
        return evaluate(binding.get());
    }

    private AssertionOutcome evaluate(ComponentBinding binding) {
        String expected = String.format("""
                the trusted party holding the certificate of controller '%s' that component '%s' is \
                bound to""", binding.controllerId(), binding.bundleId());

        if (!evidence.holdsSigner(binding.controllerId())) {
            return AssertionOutcome.failed(expected,
                    "the trusted party holds no certificate for that controller",
                    """
                    The trusted party stores the certificates used to verify the signatures of stored \
                    components, so a component's authenticity could not have been verified without one.""");
        }

        Optional<String> bound = evidence.readBoundCertificateDigest(binding.controllerId(), binding.bundleId());
        if (bound.isEmpty()) {
            return AssertionOutcome.failed(expected,
                    "the trusted party retains no copy of the component to bind a certificate to",
                    """
                    The trusted party stores the components it issued evidence for, together with the \
                    certificates those components were verified against, in case of a dispute about \
                    their origin.""");
        }

        Set<String> known = evidence.readKnownCertificateDigests(binding.controllerId());
        if (known.isEmpty()) {
            return AssertionOutcome.failed(expected,
                    "the trusted party served no readable certificate for that controller",
                    """
                    The trusted party stores the certificates used to verify the signatures of stored \
                    components, so it must serve those it holds for the controller.""");
        }

        // A certificate may be replaced after a component was signed. Signatures made beforehand
        // stay valid, so the component only has to be bound to a certificate the trusted party
        // still holds for that controller, not to the one currently active.
        if (known.stream().noneMatch(digest -> digest.equalsIgnoreCase(bound.get()))) {
            return AssertionOutcome.failed(
                    expected,
                    String.format("""
                            a component bound to certificate %s, which is not among the client \
                            certificates the trusted party holds for that controller""", bound.get()),
                    """
                    The component is bound to a certificate that is not a signing identity of its \
                    controller, so the evidence does not attribute the component to the party that \
                    originated it.""");
        }
        return AssertionOutcome.passed(expected);
    }
}
