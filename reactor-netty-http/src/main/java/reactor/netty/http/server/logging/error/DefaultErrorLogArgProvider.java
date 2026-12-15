/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging.error;

import io.netty.channel.Channel;
import org.jspecify.annotations.Nullable;
import reactor.netty.ReactorNetty;
import reactor.netty.channel.ChannelOperations;
import reactor.netty.http.server.HttpServerInfos;

import java.net.SocketAddress;
import java.time.ZonedDateTime;

/**
 * A default implementation of the args required for error log.
 *
 * @author raccoonback
 */
final class DefaultErrorLogArgProvider extends AbstractErrorLogArgProvider<DefaultErrorLogArgProvider> {

	@SuppressWarnings("NullAway")
	// Deliberately suppress "NullAway"
	// This is a lazy initialization
	private Throwable cause;
	@SuppressWarnings("NullAway")
	// Deliberately suppress "NullAway"
	// This is a lazy initialization
	private ZonedDateTime errorDateTime;
	private @Nullable HttpServerInfos httpServerInfos;

	DefaultErrorLogArgProvider(@Nullable SocketAddress remoteAddress) {
		super(remoteAddress);
	}

	@Override
	public Throwable cause() {
		return cause;
	}

	@Override
	public ZonedDateTime errorDateTime() {
		return errorDateTime;
	}

	@Override
	public DefaultErrorLogArgProvider get() {
		return this;
	}

	@Override
	public @Nullable HttpServerInfos httpServerInfos() {
		return httpServerInfos;
	}

	@SuppressWarnings("NullAway")
	// Deliberately suppress "NullAway"
	// This is a lazy initialization
	void clear() {
		cause = null;
		errorDateTime = null;
		httpServerInfos = null;
	}

	void applyConnectionInfo(Channel channel) {
		ChannelOperations<?, ?> ops = ChannelOperations.get(channel);
		if (ops instanceof HttpServerInfos) {
			this.httpServerInfos = (HttpServerInfos) ops;
		}
	}

	void applyThrowable(Throwable cause) {
		this.cause = cause;
		this.errorDateTime = ZonedDateTime.now(ReactorNetty.ZONE_ID_SYSTEM);
	}
}
