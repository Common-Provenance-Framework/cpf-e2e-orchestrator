package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.commonprovenanceframework.e2e.organization.ControllerPlacements;
import org.commonprovenanceframework.e2e.organization.Organization;

import lombok.RequiredArgsConstructor;
import java.util.List;

/**
 * Checks that the evidence served with a component verifies with the certificate it carries. That certificate
 * must also be one of the trust anchors declared for the organization of the component's controller. The
 * check fails when that organization declares no trust anchor.
 */
@ProvenanceAssertion("nro.evidenceAuthenticity")
@RequiredArgsConstructor
public class EvidenceAuthenticityAssertion implements Assertion<ComponentArguments> {

    private final NonRepudiationLookup lookup;
    private final NonRepudiationEvidenceReader evidence;
    private final ControllerPlacements placements;

    @Override
    public Class<ComponentArguments> argumentType() {
        return ComponentArguments.class;
    }

    @Override
    public AssertionOutcome assertThat(ComponentArguments arguments, AssertionContext context) {
        return switch (lookup.evidence(arguments.component(), context)) {
            case EvidenceLookup.Unavailable unavailable -> unavailable.outcome();
            case EvidenceLookup.Found found -> evaluate(found.binding(), found.component());
        };
    }

    private AssertionOutcome evaluate(ComponentBinding binding, ServedComponent served) {
        String expected = String.format(
                "authentic evidence for '%s', signed by the trusted party", binding.bundleId());
        NonRepudiationEvidence issued = served.evidence();
        if (!evidence.verifiesOnItsOwn(issued)) {
            return AssertionOutcome.failed(expected, "evidence whose signature does not verify",
                    """
                    The evidence does not verify against the certificate it carries, so its \
                    authenticity cannot be established.""");
        }

        Organization organization = placements.organizationOf(binding.controllerId());
        List<String> anchors = organization.trustedPartyCertificates();
        if (anchors.isEmpty()) {
            return AssertionOutcome.failed(expected,
                    String.format("no trust anchor declared for organization '%s'", organization.id()),
                    String.format("No trust anchor is declared for the Trusted Party of '%s'.", organization.id()));
        }

        String carried = normalized(issued.signingCertificate());
        if (anchors.stream().map(this::normalized).noneMatch(carried::equals)) {
            return AssertionOutcome.failed(expected,
                    "evidence carrying a certificate that is not a declared trust anchor",
                    String.format("""
                            The evidence verifies under the certificate it carries, but that certificate is \
                            not one of the trust anchors declared for the Trusted Party of '%s', so the \
                            evidence cannot be attributed to that trusted party.""", organization.id()));
        }

        return AssertionOutcome.passed(expected);
    }

    /**
     * @return the certificate without encoding differences, so two ways of writing the same certificate are
     *         equal
     */
    private String normalized(String certificate) {
        if (certificate == null) {
            return "";
        }
        return certificate
                .replace("-----BEGIN CERTIFICATE-----", "")
                .replace("-----END CERTIFICATE-----", "")
                .replaceAll("\\s", "");
    }
}
