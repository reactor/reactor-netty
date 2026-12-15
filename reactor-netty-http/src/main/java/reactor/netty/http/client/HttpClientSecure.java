/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import reactor.netty.http.Http2SslContextSpec;
import reactor.netty.tcp.SslProvider;

import static reactor.netty.http.client.HttpClientSecurityUtils.HOSTNAME_VERIFICATION_CONFIGURER;
import static reactor.netty.http.internal.Http3.isHttp3Available;

/**
 * Initializes the default {@link SslProvider} for the HTTP client.
 *
 * @author Stephane Maldini
 * @author Violeta Georgieva
 */
final class HttpClientSecure {

	private HttpClientSecure() {
	}

	static SslProvider defaultSslProvider(HttpClientConfig config) {
		if (config.checkProtocol(HttpClientConfig.h2)) {
			return DEFAULT_HTTP2_SSL_PROVIDER;
		}
		if (config.checkProtocol(HttpClientConfig.h3)) {
			return DEFAULT_HTTP3_SSL_PROVIDER;
		}
		else {
			return DEFAULT_HTTP_SSL_PROVIDER;
		}
	}

	@SuppressWarnings("ReferenceEquality")
	static boolean hasDefaultSslProvider(HttpClientConfig config) {
		// Reference comparison is deliberate
		return DEFAULT_HTTP_SSL_PROVIDER == config.sslProvider ||
				DEFAULT_HTTP2_SSL_PROVIDER == config.sslProvider ||
				(DEFAULT_HTTP3_SSL_PROVIDER != null && DEFAULT_HTTP3_SSL_PROVIDER == config.sslProvider);
	}

	static SslProvider sslProvider(SslProvider sslProvider) {
		return SslProvider.addHandlerConfigurator(sslProvider, HOSTNAME_VERIFICATION_CONFIGURER);
	}

	static final SslProvider HTTP2_SSL_PROVIDER = http2SslProvider();

	@SuppressWarnings("NullAway")
	private static SslProvider http2SslProvider() {
		SslProvider sslProvider;
		try {
			sslProvider = SslProvider.builder()
			                         .sslContext(Http2SslContextSpec.forClient())
			                         .build();
		}
		catch (Exception e) {
			sslProvider = null;
		}
		return sslProvider;
	}

	static final SslProvider DEFAULT_HTTP3_SSL_PROVIDER = defaultHttp3SslProvider();

	@SuppressWarnings("NullAway")
	private static SslProvider defaultHttp3SslProvider() {
		SslProvider sslProvider;
		try {
			if (!isHttp3Available()) {
				sslProvider = null;
			}
			else {
				sslProvider = SslProvider.addHandlerConfigurator(
						SslProvider.builder().sslContext(reactor.netty.http.Http3SslContextSpec.forClient()).build(),
						HOSTNAME_VERIFICATION_CONFIGURER);
			}
		}
		catch (Exception e) {
			sslProvider = null;
		}
		return sslProvider;
	}

	static final SslProvider DEFAULT_HTTP_SSL_PROVIDER =
			SslProvider.addHandlerConfigurator(SslProvider.defaultClientProvider(), HOSTNAME_VERIFICATION_CONFIGURER);

	static final SslProvider DEFAULT_HTTP2_SSL_PROVIDER =
			SslProvider.addHandlerConfigurator(HTTP2_SSL_PROVIDER, HOSTNAME_VERIFICATION_CONFIGURER);
}
