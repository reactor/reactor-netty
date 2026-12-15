/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.tcp;

import java.util.Collections;

import io.netty.channel.ChannelOption;
import io.netty.util.NetUtil;
import reactor.netty.resources.ConnectionProvider;
import reactor.netty.transport.AddressUtils;

/**
 * Provides the actual {@link TcpClient} instance.
 *
 * @author Stephane Maldini
 * @author Violeta Georgieva
 */
final class TcpClientConnect extends TcpClient {

	final TcpClientConfig config;

	// tag::snippet-code[]
	TcpClientConnect(ConnectionProvider provider) {
		this.config = new TcpClientConfig(
				provider,
				Collections.singletonMap(ChannelOption.AUTO_READ, false),
				() -> AddressUtils.createUnresolved(NetUtil.LOCALHOST.getHostAddress(), DEFAULT_PORT));
	}
	// end::snippet-code[]

	TcpClientConnect(TcpClientConfig config) {
		this.config = config;
	}

	@Override
	public TcpClientConfig configuration() {
		return config;
	}

	@Override
	protected TcpClient duplicate() {
		return new TcpClientConnect(new TcpClientConfig(config));
	}

	/**
	 * The default port for reactor-netty TCP clients. Defaults to 12012 but can be tuned via
	 * the {@code PORT} <b>environment variable</b>.
	 */
	static final int DEFAULT_PORT;
	static {
		int port;
		String portStr = null;
		try {
			portStr = System.getenv("PORT");
			port = portStr != null ? Integer.parseInt(portStr) : 12012;
		}
		catch (NumberFormatException e) {
			throw new IllegalArgumentException("Invalid environment variable [PORT=" + portStr + "].", e);
		}
		DEFAULT_PORT = port;
	}
}
