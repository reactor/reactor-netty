/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.transport;

import io.netty.channel.unix.DomainSocketAddress;

import java.net.SocketAddress;
import java.net.UnixDomainSocketAddress;

/**
 * Internal utility class for UDS on Java 17.
 *
 * @author Violeta Georgieva
 * @since 1.2.0
 */
public final class DomainSocketAddressUtils {

	/**
	 * Returns whether the {@code SocketAddress} is {@code DomainSocketAddress} or {@code UnixDomainSocketAddress}.
	 *
	 * @param socketAddress the {@code SocketAddress} to test
	 * @return whether the {@code SocketAddress} is {@code DomainSocketAddress} or {@code UnixDomainSocketAddress}
	 */
	public static boolean isDomainSocketAddress(SocketAddress socketAddress) {
		return socketAddress instanceof DomainSocketAddress || socketAddress instanceof UnixDomainSocketAddress;
	}

	/**
	 * Returns the path to the domain socket.
	 *
	 * @param socketAddress the {@code SocketAddress} to test
	 * @return the path to the domain socket
	 */
	public static String path(SocketAddress socketAddress) {
		if (socketAddress instanceof DomainSocketAddress domainSocketAddress) {
			return domainSocketAddress.path();
		}
		else if (socketAddress instanceof UnixDomainSocketAddress unixDomainSocketAddress) {
			return unixDomainSocketAddress.getPath().toString();
		}
		throw new IllegalArgumentException(socketAddress + " not supported");
	}

	private DomainSocketAddressUtils() {
	}
}
