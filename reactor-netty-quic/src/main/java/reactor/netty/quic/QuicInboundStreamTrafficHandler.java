/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.quic;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.socket.ChannelInputShutdownReadComplete;
import reactor.netty.channel.ChannelOperations;
import reactor.util.Logger;
import reactor.util.Loggers;

import static reactor.netty.ReactorNetty.format;

/**
 * {@link ChannelInboundHandlerAdapter} to handle {@code WRITE_FIN}.
 *
 * @author Violeta Georgieva
 */
final class QuicInboundStreamTrafficHandler extends ChannelInboundHandlerAdapter {

	static final QuicInboundStreamTrafficHandler  INSTANCE = new QuicInboundStreamTrafficHandler();
	static final Logger log = Loggers.getLogger(QuicInboundStreamTrafficHandler.class);

	@Override
	public boolean isSharable() {
		return true;
	}

	@Override
	public void userEventTriggered(ChannelHandlerContext ctx, Object evt) {
		if (evt == ChannelInputShutdownReadComplete.INSTANCE) {
			QuicStreamOperations ops = (QuicStreamOperations) ChannelOperations.get(ctx.channel());
			if (ops != null) {
				if (log.isDebugEnabled()) {
					log.debug(format(ops.channel(), "Remote peer sent WRITE_FIN."));
				}
				ctx.channel().config().setAutoRead(true);
				ops.onInboundComplete();
			}
		}
		ctx.fireUserEventTriggered(evt);
	}
}
