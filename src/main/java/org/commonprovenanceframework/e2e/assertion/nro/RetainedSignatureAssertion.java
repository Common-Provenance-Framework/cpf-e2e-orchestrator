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

/**
 * Checks that the trusted party keeps a signed copy of the component and that the signature is still valid
 * when the trusted party checks it again. The check fails when ingestion recorded no identifiers for the
 * component.
 */
@ProvenanceAssertion("nro.retainedSignatureVerifies")
@RequiredArgsConstructor
public class RetainedSignatureAssertion implements Assertion<ComponentArguments> {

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
        String expected = String.format(
                "the signature the trusted party retains for '%s' verifying again", binding.bundleId());

        Optional<Boolean> verifies = evidence.reverifiesComponentSignature(binding.controllerId(), binding.bundleId());
        if (verifies.isEmpty()) {
            return AssertionOutcome.failed(expected, "the trusted party retains no signed copy of the component", """
                    The trusted party stores the finalized provenance components it issued evidence \
                    for, in case of a dispute about their origin.""");
        }
        if (!verifies.get()) {
            return AssertionOutcome.failed(expected, "a retained signature the trusted party rejects", """
                    The trusted party issues evidence only after verifying the signature of \
                    the component, so the signature it retains must still verify.""");
        }
        return AssertionOutcome.passed(expected);
    }
}
