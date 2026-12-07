package org.commonprovenanceframework.e2e.nro.model;

/**
 * A finalized provenance component as one party served it, together with the non-repudiation evidence served
 * with it.
 *
 * @param bundleId the component identifier used in the request
 * @param content  the component bytes exactly as they were served, which the evidence covers
 * @param evidence the evidence served with the component, null when none was served
 */
public record ServedComponent(
        String bundleId,
        byte[] content,
        NonRepudiationEvidence evidence
) {

    public boolean hasEvidence() {
        return evidence != null;
    }
}
