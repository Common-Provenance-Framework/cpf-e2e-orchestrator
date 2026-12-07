package org.commonprovenanceframework.e2e.assertion;

import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.NonRepudiationEvidenceReader;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.NonRepudiationEvidenceBuilder.evidence;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NonRepudiationLookupTest {

    private final NonRepudiationEvidenceReader evidenceReader = mock(NonRepudiationEvidenceReader.class);
    private final NonRepudiationLookup lookup = new NonRepudiationLookup(evidenceReader);

    private final ComponentBinding headBinding = binding("solo-head").build();

    @Test
    void evidence_componentServedWithEvidence_findsIt() {
        AssertionContext context = assertionContext("single-head", headBinding);
        ServedComponent servedHead = new ServedComponent(headBinding.bundleId(), new byte[]{1, 2, 3},
                evidence().build());
        when(evidenceReader.readComponent(headBinding.controllerId(), headBinding.bundleId()))
                .thenReturn(Optional.of(servedHead));

        EvidenceLookup result = lookup.evidence("solo-head", context);

        assertThat(result).isEqualTo(new EvidenceLookup.Found(headBinding, servedHead));
    }

    @Test
    void evidence_componentServedWithoutEvidence_fails() {
        AssertionContext context = assertionContext("single-head", headBinding);
        NonRepudiationEvidence noEvidence = null;
        when(evidenceReader.readComponent(headBinding.controllerId(), headBinding.bundleId()))
                .thenReturn(Optional.of(new ServedComponent(headBinding.bundleId(), new byte[]{1, 2, 3}, noEvidence)));

        EvidenceLookup result = lookup.evidence("solo-head", context);

        assertThat(result).isInstanceOf(EvidenceLookup.Unavailable.class);
    }

    @Test
    void evidence_componentHasNoBinding_failsWithoutReading() {
        AssertionContext context = assertionContext("single-head");

        EvidenceLookup result = lookup.evidence("solo-head", context);

        assertThat(result).isInstanceOf(EvidenceLookup.Unavailable.class);
        verifyNoInteractions(evidenceReader);
    }
}
