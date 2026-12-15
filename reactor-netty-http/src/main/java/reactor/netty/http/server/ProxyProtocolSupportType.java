/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

/**
 * Proxy protocol support type, this enum class defines how the HttpServer handles proxy protocol.
 *
 * @author aftersss
 */
public enum ProxyProtocolSupportType {
	/**
	 * Each connection of the same {@link HttpServer} will auto detect whether there is proxy protocol.
	 * The {@link HttpServer} can support multiple clients(or reverse proxy server like HaProxy)
	 * with and without proxy protocol enabled at the same time.
	 */
	AUTO,

	/**
	 * Enable support for the {@code "HAProxy proxy protocol"}
	 * for deriving information about the address of the remote peer.
	 */
	ON,

	/**
	 * Disable the proxy protocol support.
	 */
	OFF
}
