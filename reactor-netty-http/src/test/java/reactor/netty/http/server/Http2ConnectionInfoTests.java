/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import reactor.netty.http.HttpProtocol;
import reactor.netty.http.client.HttpClient;

import javax.net.ssl.SSLException;

/**
 * Tests for HTTP/2.0 and {@link ConnectionInfo}.
 *
 * @author Violeta Georgieva
 * @since 1.0.0
 */
class Http2ConnectionInfoTests extends ConnectionInfoTests {
	@Override
	protected HttpClient customizeClientOptions(HttpClient httpClient) {
		try {
			SslContext ctx = SslContextBuilder.forClient()
			                                  .trustManager(InsecureTrustManagerFactory.INSTANCE).build();
			return httpClient.protocol(HttpProtocol.H2)
			                 .secure(ssl -> ssl.sslContext(ctx));
		}
		catch (SSLException e) {
			throw new RuntimeException(e);
		}
	}

	@Override
	protected HttpServer customizeServerOptions(HttpServer httpServer) {
		try {
			SslContext ctx = SslContextBuilder.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem()).build();
			return httpServer.protocol(HttpProtocol.H2)
			                 .secure(ssl -> ssl.sslContext(ctx));
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	@Override
	protected String expectedScheme() {
		return "https";
	}

	@Override
	void forwardedHostEmptyHostHeader() {
		// HTTP/2 does not allow ':authority' to be empty
		// https://datatracker.ietf.org/doc/html/rfc9113#section-8.3.1
	}

	@Override
	void noHeadersEmptyHostHeader() {
		// HTTP/2 does not allow ':authority' to be empty
		// https://datatracker.ietf.org/doc/html/rfc9113#section-8.3.1
	}

	@Override
	void xForwardedHostEmptyHostHeader(boolean useCustomForwardedHandler) {
		// HTTP/2 does not allow ':authority' to be empty
		// https://datatracker.ietf.org/doc/html/rfc9113#section-8.3.1
	}
}
