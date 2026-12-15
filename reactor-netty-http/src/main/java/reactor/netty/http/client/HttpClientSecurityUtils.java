/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import io.netty.handler.ssl.SslHandler;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLParameters;
import java.util.function.Consumer;

/**
 * Provides utilities for {@link HttpClient} SSL/TLS configuration.
 *
 * @author Violeta Georgieva
 * @since 1.0.7
 */
public final class HttpClientSecurityUtils {

	/**
	 * Enables the hostname verification.
	 */
	public static final Consumer<? super SslHandler> HOSTNAME_VERIFICATION_CONFIGURER = handler -> {
		SSLEngine sslEngine = handler.engine();
		SSLParameters sslParameters = sslEngine.getSSLParameters();
		sslParameters.setEndpointIdentificationAlgorithm("HTTPS");
		sslEngine.setSSLParameters(sslParameters);
	};

	private HttpClientSecurityUtils() {
	}
}
