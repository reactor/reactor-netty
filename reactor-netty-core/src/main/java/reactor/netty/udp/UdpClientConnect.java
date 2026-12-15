/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.udp;

import io.netty.channel.ChannelOption;
import io.netty.util.NetUtil;
import reactor.netty.resources.ConnectionProvider;

import java.net.InetSocketAddress;
import java.util.Collections;

/**
 * Provides the actual {@link UdpClient} instance.
 *
 * @author Stephane Maldini
 * @author Violeta Georgieva
 */
final class UdpClientConnect extends UdpClient {

	static final UdpClientConnect INSTANCE = new UdpClientConnect();

	final UdpClientConfig config;

	// tag::snippet-code[]
	UdpClientConnect() {
		this.config = new UdpClientConfig(
				ConnectionProvider.newConnection(),
				Collections.singletonMap(ChannelOption.AUTO_READ, false),
				() -> new InetSocketAddress(NetUtil.LOCALHOST, DEFAULT_PORT));
	}
	// end::snippet-code[]

	UdpClientConnect(UdpClientConfig config) {
		this.config = config;
	}

	@Override
	public UdpClientConfig configuration() {
		return config;
	}

	@Override
	protected UdpClient duplicate() {
		return new UdpClientConnect(new UdpClientConfig(config));
	}

	/**
	 * The default port for reactor-netty UDP clients. Defaults to 12012 but can be tuned via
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
