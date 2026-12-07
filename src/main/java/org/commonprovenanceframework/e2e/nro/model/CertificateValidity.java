package org.commonprovenanceframework.e2e.nro.model;

import java.time.Instant;

/**
 * The period when a certificate is valid. It is used to check that evidence was signed while its certificate
 * was still valid.
 *
 * @param notBefore when the certificate starts being valid
 * @param notAfter  when the certificate stops being valid
 */
public record CertificateValidity(Instant notBefore, Instant notAfter) {

    public boolean covers(Instant moment) {
        return !moment.isBefore(notBefore) && !moment.isAfter(notAfter);
    }
}
