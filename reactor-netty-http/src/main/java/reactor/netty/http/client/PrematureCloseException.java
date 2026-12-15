/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import io.netty.channel.ChannelInboundHandler;
import reactor.netty.channel.ChannelOperations;

import java.io.IOException;

/**
 * An error for signalling that the connection was closed prematurely
 * {@link ChannelInboundHandler#channelInactive(io.netty.channel.ChannelHandlerContext)},
 * {@link ChannelOperations#onInboundClose()},
 * {@link ChannelOperations#onInboundError(Throwable)}.
 *
 * @author Violeta Georgieva
 */
public final class PrematureCloseException extends IOException {

	@SuppressWarnings("StaticAssignmentOfThrowable")
	public static final PrematureCloseException TEST_EXCEPTION =
			new PrematureCloseException("Simulated prematurely closed connection");

	PrematureCloseException(String message) {
		super(message);
	}

	PrematureCloseException(Throwable throwable) {
		super(throwable);
	}

	@Override
	public synchronized Throwable fillInStackTrace() {
		// omit stacktrace for this exception
		return this;
	}

	private static final long serialVersionUID = -3569621032752341973L;
}
