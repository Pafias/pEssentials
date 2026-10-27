package me.pafias.pessentials.redis;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;

/**
 * What's needed to talk to Redis over TLS.
 */
final class RedisTls {

    private RedisTls() {
    }

    /**
     * @param caCert the certificate (PEM) of the CA that signed Redis' certificate, or null to trust the same CAs as Java does
     */
    static SSLSocketFactory socketFactory(File caCert) throws GeneralSecurityException, IOException {
        TrustManager[] trustManagers = null;
        if (caCert != null) {
            final KeyStore trustStore = KeyStore.getInstance(KeyStore.getDefaultType());
            trustStore.load(null, null);
            try (InputStream input = new FileInputStream(caCert)) {
                int index = 0;
                for (final Certificate certificate : CertificateFactory.getInstance("X.509").generateCertificates(input))
                    trustStore.setCertificateEntry("ca" + index++, certificate);
                if (index == 0)
                    throw new GeneralSecurityException("No certificates found in " + caCert);
            }
            final TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            factory.init(trustStore);
            trustManagers = factory.getTrustManagers();
        }
        // Java 7 only turns on TLS 1.0 for a plain "TLS" context, which Redis refuses
        final SSLContext context = SSLContext.getInstance("TLSv1.2");
        context.init(null, trustManagers, null);
        return context.getSocketFactory();
    }

    /**
     * Makes sure the certificate is for the host we connect to, which Jedis doesn't check by itself.
     */
    static SSLParameters parameters() {
        final SSLParameters parameters = new SSLParameters();
        parameters.setEndpointIdentificationAlgorithm("HTTPS");
        return parameters;
    }

}
