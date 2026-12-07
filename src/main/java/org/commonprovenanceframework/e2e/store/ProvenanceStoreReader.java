package org.commonprovenanceframework.e2e.store;

import java.util.Optional;
import org.commonprovenanceframework.e2e.store.model.GraphComparison;
import org.commonprovenanceframework.e2e.store.model.Resolution;
import org.commonprovenanceframework.e2e.store.model.StoredComponent;
import org.commonprovenanceframework.e2e.store.model.StoredMetaComponent;

/**
 * Reads finalized provenance components from the Store and gives them to checks as traversal structures. So
 * checks never deal with transport, encoding or the provenance model.
 */
public interface ProvenanceStoreReader {

    /**
     * Reads a whole component, including its domain-specific part.
     *
     * @param controllerId the provenance controller that finalized the component
     * @param bundleId     the component identifier
     * @return the component, empty when the Store does not serve it
     */
    Optional<StoredComponent> readComponent(String controllerId, String bundleId);

    /**
     * Reads a base64-encoded PROV-JSON graph that did not come from the Store, in the same way as a served
     * component.
     *
     * @param bundleId     the component identifier that the graph is read for
     * @param encodedGraph the base64-encoded PROV-JSON graph
     * @return the component that the graph describes
     * @throws UnreadableComponentException when the text is not base64 or the graph cannot be parsed
     */
    StoredComponent parseComponent(String bundleId, String encodedGraph);

    /**
     * Compares a submitted graph with the component that the Store serves under the same identifier. It
     * compares the bytes first. When the bytes differ, it compares the provenance statements of the two
     * graphs.
     *
     * @param controllerId   the provenance controller that finalized the component
     * @param bundleId       the component identifier
     * @param submittedGraph the base64-encoded PROV-JSON graph that was submitted
     * @return the comparison, empty when the Store does not serve the component
     * @throws UnreadableComponentException when one of the graphs is not base64 or cannot be parsed
     */
    Optional<GraphComparison> compareWithServed(String controllerId, String bundleId, String submittedGraph);

    /**
     * Reads only the traversal information of a component.
     *
     * @param controllerId the provenance controller that finalized the component
     * @param bundleId     the component identifier
     * @return the traversal information, empty when the Store does not serve it
     */
    Optional<StoredComponent> readTraversalInformation(String controllerId, String bundleId);

    /**
     * Requests any full address and reads the graph in the answer, in the same way as a served component. The
     * address can be a component identifier that a connector references, or a service address followed by an
     * identifier.
     *
     * @param address the full address to request
     * @return the component. It is empty when the address does not answer, answers with an error status,
     *         answers with something that is not a document, or the document holds no graph or an empty one.
     * @throws UnreadableComponentException when the graph is not base64 or cannot be parsed. The address is
     *                                      then used as the bundle identifier.
     */
    Optional<StoredComponent> readComponentAt(String address);

    /**
     * Requests the full identifier of a meta-component and reads the graph in the answer. It never throws
     * because of an answer. A found meta-component always carries the identifier of its bundle.
     *
     * @param identifier the full identifier to request
     * @return Found with the meta-component when the answer holds a graph of exactly one bundle and no
     *         statement outside it. NotFound when the identifier is not an absolute address or the answer is
     *         not found. ServiceFailed for any other error status or when there is no answer. Unreadable when
     *         the answer is not a document, holds no graph, or its graph is not base64, cannot be parsed or
     *         is not a single bundle.
     */
    Resolution<StoredMetaComponent> resolveMetaComponent(String identifier);
}
