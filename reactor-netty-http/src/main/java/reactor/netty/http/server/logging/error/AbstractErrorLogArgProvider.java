/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging.error;

import org.jspecify.annotations.Nullable;

import java.net.SocketAddress;
import java.util.function.Supplier;

/**
 * A provider of the args required for error log.
 *
 * @author raccoonback
 * @author Violeta Georgieva
 */
abstract class AbstractErrorLogArgProvider<SELF extends AbstractErrorLogArgProvider<SELF>>
		implements ErrorLogArgProvider, Supplier<SELF> {

	final @Nullable SocketAddress remoteAddress;

	AbstractErrorLogArgProvider(@Nullable SocketAddress remoteAddress) {
		this.remoteAddress = remoteAddress;
	}

	@Override
	public @Nullable SocketAddress remoteAddress() {
		return remoteAddress;
	}
}
