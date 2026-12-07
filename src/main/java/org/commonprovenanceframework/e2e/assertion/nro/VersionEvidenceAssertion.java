package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.Assertion;
import org.commonprovenanceframework.e2e.assertion.ProvenanceAssertion;
import org.commonprovenanceframework.e2e.assertion.StoredComponentLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import lombok.RequiredArgsConstructor;
import java.util.List;
import java.util.Optional;

/**
 * Checks that every recorded version of a component is served with evidence. The evidence must verify and
 * must match the digest of that version.
 */
@ProvenanceAssertion("nro.versionEvidence")
@RequiredArgsConstructor
public class VersionEvidenceAssertion implements Assertion<ComponentArguments> {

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
        List<String> versions = binding.get().versionIds();
        String expected = String.format("all %d version(s) of '%s' served with evidence that verifies and attests their digest",
                versions.size(), arguments.component());
        if (versions.isEmpty()) {
            return AssertionOutcome.failed(expected, "ingestion recorded no version", String.format("""
                    Ingestion finished without recording any version of component '%s', \
                    so no evidence could be read for it.""", arguments.component()));
        }
        List<String> problems = versions.stream()
                .flatMap(version -> problem(binding.get().controllerId(), version).stream()).toList();
        return problems.isEmpty() ? AssertionOutcome.passed(expected) : AssertionOutcome.failed(expected,
                String.join("; ", problems), """
                Every recorded version must be served with evidence that verifies against the certificate it carries \
                and attests the digest of the version as served.""");
    }

    private Optional<String> problem(String controllerId, String version) {
        Optional<ServedComponent> served;
        try {
            served = evidence.readComponent(controllerId, version);
        } catch (RuntimeException e) {
            return Optional.of(String.format("the evidence of version '%s' could not be read: %s", version, e.getMessage()));
        }
        if (served.isEmpty() || !served.get().hasEvidence()) {
            return Optional.of(String.format(served.isEmpty() ? "version '%s' is not served" : "version '%s' was served without evidence", version));
        }
        NonRepudiationEvidence issued = served.get().evidence();
        if (!evidence.verifiesOnItsOwn(issued)) {
            return Optional.of(String.format("the evidence of version '%s' does not verify against the certificate it carries", version));
        }
        Optional<String> digest = evidence.digestOf(served.get().content(), issued.hashAlgorithm());
        if (digest.isEmpty()) {
            return Optional.of(String.format("the digest of version '%s' could not be recomputed with the hash algorithm its evidence names", version));
        }
        String attested = issued.componentDigest();
        return attested == null || attested.isBlank() || !attested.equalsIgnoreCase(digest.get())
                ? Optional.of(String.format("version '%s' digests to %s, which its evidence does not attest", version, digest.get()))
                : Optional.empty();
    }
}
