/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty;

import java.net.InetSocketAddress;
import java.net.SocketAddress;

/**
 * Holds contextual information for the underlying server.
 *
 * @author Stephane Maldini
 * @author Violeta Georgieva
 * @since 0.8
 */
public interface DisposableServer extends DisposableChannel {

	@Override
	default SocketAddress address() {
		return channel().localAddress();
	}

	/**
	 * Returns the server's host string. That is, the hostname or in case the server was bound
	 * to a literal IP address, the IP string representation (rather than performing a reverse-DNS
	 * lookup).
	 *
	 * @return the host string, without reverse DNS lookup
	 * @throws UnsupportedOperationException when Unix Domain Sockets
	 * @see DisposableChannel#address()
	 * @see InetSocketAddress#getHostString()
	 */
	default String host() {
		throw new UnsupportedOperationException();
	}

	/**
	 * Returns the server's path to the domain socket.
	 * Returns {@code null} in case it is not Unix Domain Sockets.
	 *
	 * @return the path to the domain socket
	 * @throws UnsupportedOperationException when it is not Unix Domain Sockets
	 * @since 1.0.0
	 */
	default String path() {
		throw new UnsupportedOperationException();
	}

	/**
	 * Returns this server's port.
	 *
	 * @return The port the server is bound to.
	 * @throws UnsupportedOperationException when Unix Domain Sockets
	 */
	default int port() {
		throw new UnsupportedOperationException();
	}
}