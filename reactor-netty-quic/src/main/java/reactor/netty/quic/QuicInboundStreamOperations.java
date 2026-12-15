/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.quic;

import reactor.netty.Connection;
import reactor.netty.ConnectionObserver;
import reactor.netty.channel.ChannelOperations;

import static reactor.netty.ReactorNetty.format;

/**
 * An inbound QUIC stream ready {@link ChannelOperations} with state management for FIN.
 * After sending FIN it's not possible anymore to write data, the stream will be terminated.
 *
 * @author Violeta Georgieva
 */
final class QuicInboundStreamOperations extends QuicStreamOperations {

	QuicInboundStreamOperations(Connection connection, ConnectionObserver listener) {
		super(connection, listener);
	}

	@Override
	protected void onOutboundComplete() {
		if (log.isDebugEnabled()) {
			log.debug(format(channel(), "Outbound completed. Sending WRITE_FIN."));
		}

		sendFinNow(f -> terminate());
	}
}
