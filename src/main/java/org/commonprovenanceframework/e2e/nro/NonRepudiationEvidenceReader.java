package org.commonprovenanceframework.e2e.nro;

import org.commonprovenanceframework.e2e.nro.model.CertificateValidity;
import org.commonprovenanceframework.e2e.nro.model.NonRepudiationEvidence;
import org.commonprovenanceframework.e2e.nro.model.ServedComponent;
import org.commonprovenanceframework.e2e.nro.model.TrustedPartyIdentity;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Reads finalized provenance components and the non-repudiation evidence created for them. It reads from both
 * parties that the non-repudiation policy expects to hold the evidence. These are the provenance processor
 * that serves the component and the trusted party that issued the evidence. Checks never deal with transport,
 * encoding or the format of the evidence token.
 */
public interface NonRepudiationEvidenceReader {

    /**
     * Reads a whole component from the provenance processor, with the evidence it serves.
     *
     * @param controllerId the provenance controller that finalized the component
     * @param bundleId     the component identifier
     * @return the component, empty when the processor does not serve it
     */
    Optional<ServedComponent> readComponent(String controllerId, String bundleId);

    /**
     * Reads only the traversal information of a component, with the evidence served for it.
     *
     * @param controllerId the provenance controller that finalized the component
     * @param bundleId     the component identifier
     * @return the traversal information, empty when the processor does not serve it
     */
    Optional<ServedComponent> readTraversalInformation(String controllerId, String bundleId);

    /**
     * Reads only the domain-specific part of a component, with the evidence served for it.
     *
     * @param controllerId the provenance controller that finalized the component
     * @param bundleId     the component identifier
     * @return the domain-specific part, empty when the processor does not serve it
     */
    Optional<ServedComponent> readDomainSpecificPart(String controllerId, String bundleId);

    /**
     * Reads the copy of a component that the trusted party keeps, separately from the processor.
     *
     * @param controllerId the provenance controller that finalized the component
     * @param bundleId     the component identifier
     * @return the bytes of the kept component, empty when the trusted party keeps none
     */
    Optional<byte[]> readRetainedComponent(String controllerId, String bundleId);

    /**
     * Reads the evidence that the trusted party keeps, separately from the processor.
     *
     * @param controllerId the provenance controller that finalized the component
     * @param bundleId     the component identifier
     * @return every piece of evidence kept for that component, empty when there is none
     */
    List<NonRepudiationEvidence> readRetainedEvidence(String controllerId, String bundleId);

    /**
     * @param controllerId the provenance controller whose trusted party is asked
     * @return the identity that the trusted party publishes, empty when it cannot be reached
     */
    Optional<TrustedPartyIdentity> readTrustedPartyIdentity(String controllerId);

    /**
     * @param controllerId the provenance controller to look up
     * @return true when the trusted party holds a signing identity for it
     */
    boolean holdsSigner(String controllerId);

    /**
     * @param controllerId the provenance controller that finalized the component
     * @param bundleId     the component identifier
     * @return the digest of the certificate that the kept component is bound to, empty when the trusted party
     *         keeps no component with that identifier
     */
    Optional<String> readBoundCertificateDigest(String controllerId, String bundleId);

    /**
     * Asks the trusted party to verify again the signature it holds for a component.
     *
     * @param controllerId the provenance controller that finalized the component
     * @param bundleId     the component identifier
     * @return empty when the trusted party keeps nothing to verify, otherwise true when the signature is
     *         still valid
     */
    Optional<Boolean> reverifiesComponentSignature(String controllerId, String bundleId);

    /**
     * Verifies evidence using only what the evidence itself carries. This way, nothing fetched from another
     * place can make evidence look valid when it is not.
     *
     * @param evidence the evidence to verify
     * @return true when the evidence verifies with the certificate it carries
     */
    boolean verifiesOnItsOwn(NonRepudiationEvidence evidence);

    /**
     * Returns every certificate that the trusted party holds for a provenance controller, including the
     * revoked ones. A component signed before a certificate was replaced still belongs to its controller. So
     * the certificate it is bound to does not have to be the current one.
     *
     * @param controllerId the provenance controller to look up
     * @return the digests of the certificates held for it, empty when there are none
     */
    Set<String> readKnownCertificateDigests(String controllerId);

    /**
     * @param certificate the certificate to read
     * @return the period when the certificate is valid, empty when it cannot be read
     */
    Optional<CertificateValidity> validityOf(String certificate);

    /**
     * Computes the digest of component content in the way that the evidence says.
     *
     * @param content       the component bytes as they were served
     * @param hashAlgorithm the algorithm that the evidence names
     * @return the digest, empty when the algorithm is unknown or not named
     */
    Optional<String> digestOf(byte[] content, String hashAlgorithm);
}
