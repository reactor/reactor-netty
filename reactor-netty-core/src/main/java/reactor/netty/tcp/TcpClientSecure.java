/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.tcp;

import reactor.util.Logger;
import reactor.util.Loggers;

/**
 * Initializes the default {@link SslProvider} for the TCP client.
 *
 * @author Stephane Maldini
 * @author Violeta Georgieva
 */
final class TcpClientSecure {

	private static final Logger log = Loggers.getLogger(TcpClientSecure.class);

	static final SslProvider DEFAULT_SSL_PROVIDER = defaultSslProvider();

	@SuppressWarnings("NullAway")
	private static SslProvider defaultSslProvider() {
		SslProvider sslProvider;
		try {
			sslProvider =
					SslProvider.builder()
					           .sslContext(TcpSslContextSpec.forClient())
					           .build();
		}
		catch (Exception e) {
			log.error("Failed to build default ssl provider", e);
			sslProvider = null;
		}
		return sslProvider;
	}
}
