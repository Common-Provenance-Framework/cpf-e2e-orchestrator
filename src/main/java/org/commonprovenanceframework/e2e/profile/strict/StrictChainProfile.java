package org.commonprovenanceframework.e2e.profile.strict;

import org.commonprovenanceframework.e2e.assertion.chain.BackwardConnectorAssertion;
import org.commonprovenanceframework.e2e.assertion.chain.ChainHeadAssertion;
import org.commonprovenanceframework.e2e.assertion.chain.ComponentAvailableAssertion;
import org.commonprovenanceframework.e2e.assertion.chain.ConnectorAttributesAssertion;
import org.commonprovenanceframework.e2e.assertion.chain.DescribedObjectsAssertion;
import org.commonprovenanceframework.e2e.assertion.chain.ForwardConnectorAssertion;
import org.commonprovenanceframework.e2e.assertion.chain.ForwardLinkAssertion;
import org.commonprovenanceframework.e2e.assertion.chain.MainActivityAssertion;
import org.commonprovenanceframework.e2e.assertion.chain.MetaComponentAssertion;
import org.commonprovenanceframework.e2e.assertion.chain.MetaComponentValidAssertion;
import org.commonprovenanceframework.e2e.assertion.chain.ServedAsSubmittedAssertion;
import org.commonprovenanceframework.e2e.profile.AssertionProfile;
import org.commonprovenanceframework.e2e.profile.ChainUnderTest;
import org.commonprovenanceframework.e2e.profile.ExpectationFactory;
import org.commonprovenanceframework.e2e.profile.ProvenanceAssertionProfile;
import org.commonprovenanceframework.e2e.scenario.model.ExpectationSpec;

import lombok.RequiredArgsConstructor;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks that the stored chain is exactly the chain that the scenario declares. The Store serves every
 * component. Each component has one main activity and carries the connectors it was finalized with, with
 * their mandatory attributes. It identifies its described objects by the external identifiers they were
 * recorded with. Its meta-component records it, is a single bundle with the identifier it was requested by,
 * and is a valid PROV graph. A component that starts a chain has no backward connector. Every declared link
 * exists as a backward connector and as a forward link in the latest version of the precursor. The service
 * that each forward link names serves the receiver's component. The Store serves every version that the
 * declared chain gives a component as it was submitted.
 */
@ProvenanceAssertionProfile("strict-chain")
@RequiredArgsConstructor
public class StrictChainProfile implements AssertionProfile {

    private static final String COMPONENT_AVAILABLE = "storage.componentAvailable";
    private static final String MAIN_ACTIVITY = "chain.mainActivity";
    private static final String FORWARD_CONNECTOR = "chain.forwardConnector";
    private static final String CONNECTOR_ATTRIBUTES = "chain.connectorAttributes";
    private static final String CHAIN_HEAD = "chain.chainHead";
    private static final String BACKWARD_CONNECTOR = "chain.backwardConnector";
    private static final String META_COMPONENT = "chain.metaComponent";
    private static final String META_COMPONENT_VALID = "chain.metaComponentValid";
    private static final String FORWARD_LINK = "chain.forwardLink";
    private static final String DESCRIBED_OBJECTS = "chain.describedObjects";
    private static final String SERVED_AS_SUBMITTED = "storage.servedAsSubmitted";
    private static final String FORWARD_LINK_SERVICE_RESOLVES = "chain.forwardLinkServiceResolves";

    private final ExpectationFactory expectations;

    @Override
    public List<ExpectationSpec> expectationsFor(ChainUnderTest chain) {
        List<ExpectationSpec> expected = new ArrayList<>();
        for (String component : chain.components()) {
            expected.add(expectations.of(
                    COMPONENT_AVAILABLE, component, new ComponentAvailableAssertion.Arguments(component)));
            expected.add(expectations.of(
                    MAIN_ACTIVITY, component, new MainActivityAssertion.Arguments(component)));
            expected.add(expectations.of(
                    FORWARD_CONNECTOR, component, new ForwardConnectorAssertion.Arguments(component)));
            expected.add(expectations.of(
                    CONNECTOR_ATTRIBUTES, component, new ConnectorAttributesAssertion.Arguments(component)));
            expected.add(expectations.of(
                    META_COMPONENT, component, new MetaComponentAssertion.Arguments(component)));
            expected.add(expectations.of(
                    META_COMPONENT_VALID, component, new MetaComponentValidAssertion.Arguments(component)));
            expected.add(expectations.of(
                    DESCRIBED_OBJECTS, component, new DescribedObjectsAssertion.Arguments(component)));
            for (int version = 1; version <= chain.versionsOf(component); version++) {
                expected.add(expectations.of(
                        SERVED_AS_SUBMITTED,
                        String.format("%s-v%d", component, version),
                        new ServedAsSubmittedAssertion.Arguments(component, version)));
            }

            List<String> precursors = chain.precursorsOf(component);
            if (precursors.isEmpty()) {
                expected.add(expectations.of(
                        CHAIN_HEAD, component, new ChainHeadAssertion.Arguments(component)));
            }
            for (String precursor : precursors) {
                expected.add(expectations.of(
                        BACKWARD_CONNECTOR,
                        String.format("%s-from-%s", component, precursor),
                        new BackwardConnectorAssertion.Arguments(component, precursor)));
                expected.add(expectations.of(
                        FORWARD_LINK,
                        String.format("%s-from-%s", component, precursor),
                        new ForwardLinkAssertion.Arguments(component, precursor)));
                expected.add(expectations.of(
                        FORWARD_LINK_SERVICE_RESOLVES,
                        String.format("%s-from-%s", component, precursor),
                        new ForwardLinkAssertion.Arguments(component, precursor)));
            }
        }
        return expected;
    }
}