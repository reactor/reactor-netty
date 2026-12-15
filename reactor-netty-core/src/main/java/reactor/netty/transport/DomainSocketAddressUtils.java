/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.transport;

import io.netty.channel.unix.DomainSocketAddress;

import java.net.SocketAddress;

/**
 * Internal utility class for UDS on Java 8.
 *
 * @author Violeta Georgieva
 * @since 1.2.0
 */
public final class DomainSocketAddressUtils {

	/**
	 * Returns whether the {@code SocketAddress} is {@code DomainSocketAddress}.
	 *
	 * @param socketAddress the {@code SocketAddress} to test
	 * @return whether the {@code SocketAddress} is {@code DomainSocketAddress}
	 */
	public static boolean isDomainSocketAddress(SocketAddress socketAddress) {
		return socketAddress instanceof DomainSocketAddress;
	}

	/**
	 * Returns the path to the domain socket.
	 *
	 * @param socketAddress the {@code SocketAddress} to test
	 * @return the path to the domain socket
	 */
	public static String path(SocketAddress socketAddress) {
		if (isDomainSocketAddress(socketAddress)) {
			return ((DomainSocketAddress) socketAddress).path();
		}
		throw new IllegalArgumentException(socketAddress + " not supported");
	}

	private DomainSocketAddressUtils() {
	}
}
