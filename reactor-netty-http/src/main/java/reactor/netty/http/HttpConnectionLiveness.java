/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http;

import io.netty.channel.ChannelHandlerContext;
import reactor.util.Logger;
import reactor.util.Loggers;

import static reactor.netty.ReactorNetty.format;

/**
 * Interface for checking the liveness of an HTTP connection.
 * This interface provides methods to cancel started probes or any active work,
 * process messages received from the remote peer, and start probing the connection for the liveness.
 *
 * @author raccoonback
 * @author Violeta Georgieva
 * @since 1.2.12
 */
public interface HttpConnectionLiveness {

	Logger log = Loggers.getLogger(HttpConnectionLiveness.class);

	/**
	 * {@link HttpConnectionLiveness} that immediately closes the HTTP connection on read idle, without starting any probing.
	 */
	HttpConnectionLiveness CLOSE = new HttpConnectionLiveness() {

		@Override
		public void cancel() {
			// no op
		}

		@Override
		@SuppressWarnings("FutureReturnValueIgnored")
		public void check(ChannelHandlerContext ctx) {
			if (log.isDebugEnabled()) {
				log.debug(format(ctx.channel(), "Connection was idle, as per configuration the connection will be closed."));
			}
			// FutureReturnValueIgnored is deliberate
			ctx.close();
		}

		@Override
		public void receive(Object msg) {
			// no op
		}
	};

	/**
	 * Cancels started probes or any active work.
	 */
	void cancel();

	/**
	 * Closes or starts probing the connection for the liveness.
	 *
	 * @param ctx the {@link ChannelHandlerContext} of the connection
	 */
	void check(ChannelHandlerContext ctx);

	/**
	 * Processes messages received from the remote peer.
	 *
	 * @param msg the message received from the remote peer
	 */
	void receive(Object msg);
}
