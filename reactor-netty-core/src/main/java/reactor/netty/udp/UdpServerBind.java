/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.udp;

import io.netty.channel.ChannelOption;
import io.netty.util.NetUtil;
import reactor.core.publisher.Mono;
import reactor.netty.Connection;
import reactor.netty.ConnectionObserver;
import reactor.netty.resources.ConnectionProvider;

import java.net.InetSocketAddress;
import java.util.Collections;
import java.util.function.Consumer;

/**
 * Provides the actual {@link UdpServer} instance.
 *
 * @author Stephane Maldini
 * @author Violeta Georgieva
 */
final class UdpServerBind extends UdpServer {

	static final UdpServerBind INSTANCE = new UdpServerBind();

	final UdpServerConfig config;

	// tag::snippet-code[]
	UdpServerBind() {
		this.config = new UdpServerConfig(
				Collections.singletonMap(ChannelOption.AUTO_READ, false),
				() -> new InetSocketAddress(NetUtil.LOCALHOST, DEFAULT_PORT));
	}
	// end::snippet-code[]

	UdpServerBind(UdpServerConfig config) {
		this.config = config;
	}

	@Override
	public Mono<? extends Connection> bind() {
		UdpServerConfig conf = configuration();

		ConnectionObserver observer = config.defaultConnectionObserver().then(config.connectionObserver());

		Mono<? extends Connection> mono = ConnectionProvider.newConnection()
		                                                    .acquire(conf, observer, null, null);
		Consumer<? super UdpServerConfig> doOnBind = conf.doOnBind();
		if (doOnBind != null) {
			mono = mono.doOnSubscribe(s -> doOnBind.accept(conf));
		}
		return mono;
	}

	@Override
	public UdpServerConfig configuration() {
		return config;
	}

	@Override
	protected UdpServer duplicate() {
		return new UdpServerBind(new UdpServerConfig(config));
	}

	/**
	 * The default port for reactor-netty UDP servers. Defaults to 12012 but can be tuned via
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
