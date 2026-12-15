/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging.error;

import org.jspecify.annotations.Nullable;
import reactor.netty.http.server.ConnectionInformation;
import reactor.netty.http.server.HttpServerInfos;

import java.net.SocketAddress;
import java.time.ZonedDateTime;
import java.util.function.BiFunction;

/**
 * A provider of the args required for error log.
 *
 * @author raccoonback
 * @since 1.2.6
 */
public interface ErrorLogArgProvider {

	/**
	 * Returns the date-time of the moment when the exception occurred.
	 *
	 * @return zoned date-time
	 */
	ZonedDateTime errorDateTime();

	/**
	 * Returns the address of the remote peer or possibly {@code null} in case of Unix Domain Sockets.
	 *
	 * @return the peer's address
	 */
	@Nullable
	SocketAddress remoteAddress();

	/**
	 * Returns information about the HTTP server-side connection information.
	 * <p> Note that the {@link ConnectionInformation#remoteAddress()} will return the forwarded
	 * remote client address if the server is configured in forwarded mode.
	 *
	 * @return HTTP server-side connection information
	 * @see reactor.netty.http.server.HttpServer#forwarded(BiFunction)
	 */
	@Nullable HttpServerInfos httpServerInfos();

	/**
	 * Returns the exception that occurred.
	 *
	 * @return exception
	 */
	Throwable cause();
}
