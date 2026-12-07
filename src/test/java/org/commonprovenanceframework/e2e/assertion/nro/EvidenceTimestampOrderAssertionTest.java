package org.commonprovenanceframework.e2e.assertion.nro;

import org.commonprovenanceframework.e2e.assertion.NonRepudiationLookup;
import org.commonprovenanceframework.e2e.assertion.model.AssertionContext;
import org.commonprovenanceframework.e2e.assertion.model.AssertionOutcome;
import org.commonprovenanceframework.e2e.assertion.model.EvidenceLookup;
import org.commonprovenanceframework.e2e.assertion.nro.model.ComponentArguments;
import org.commonprovenanceframework.e2e.ingestion.model.ComponentBinding;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.commonprovenanceframework.e2e.support.ComponentBindingBuilder.binding;
import static org.commonprovenanceframework.e2e.support.NonRepudiationEvidenceBuilder.evidence;
import static org.commonprovenanceframework.e2e.support.ScenarioFixtures.assertionContext;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EvidenceTimestampOrderAssertionTest {

    private static final Instant ISSUED_AT = Instant.parse("2026-06-01T10:00:00Z");

    private final NonRepudiationLookup nonRepudiation = mock(NonRepudiationLookup.class);
    private final EvidenceTimestampOrderAssertion assertion = new EvidenceTimestampOrderAssertion(
            nonRepudiation, new EvidenceClockProperties(Duration.ofSeconds(2)));

    private final ComponentBinding headBinding = binding("solo-head").build();
    private final AssertionContext context = assertionContext("single-head", headBinding);

    @Test
    void assertThat_componentFinalizedBeforeTheEvidenceWasIssued_passes() {
        givenHeadFinalizedAt(Instant.parse("2026-06-01T09:59:57Z"));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_componentFinalizedAfterTheEvidenceWithinTheClockTolerance_passes() {
        givenHeadFinalizedAt(Instant.parse("2026-06-01T10:00:00.500Z"));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Passed.class);
    }

    @Test
    void assertThat_componentFinalizedAfterTheEvidenceBeyondTheClockTolerance_fails() {
        givenHeadFinalizedAt(Instant.parse("2026-06-01T10:00:05Z"));

        AssertionOutcome outcome = assertion.assertThat(new ComponentArguments("solo-head"), context);

        assertThat(outcome).isInstanceOf(AssertionOutcome.Failed.class);
    }

    private void givenHeadFinalizedAt(Instant finalizedAt) {
        ServedComponent servedHead = new ServedComponent(headBinding.bundleId(), new byte[0],
                evidence().issuedAt(ISSUED_AT).componentFinalizedAt(finalizedAt).build());
        when(nonRepudiation.evidence("solo-head", context)).thenReturn(new EvidenceLookup.Found(headBinding, servedHead));
    }
}
