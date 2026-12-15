/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.quic;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.socket.ChannelInputShutdownReadComplete;
import reactor.util.Logger;
import reactor.util.Loggers;

import static reactor.netty.ReactorNetty.format;

/**
 * {@link ChannelInboundHandlerAdapter} to handle {@code WRITE_FIN}.
 *
 * @author Violeta Georgieva
 */
final class QuicOutboundStreamTrafficHandler extends ChannelInboundHandlerAdapter {

	static final QuicOutboundStreamTrafficHandler INSTANCE = new QuicOutboundStreamTrafficHandler();
	static final Logger log = Loggers.getLogger(QuicOutboundStreamTrafficHandler.class);

	@Override
	public boolean isSharable() {
		return true;
	}

	@Override
	public void userEventTriggered(ChannelHandlerContext ctx, Object evt) {
		if (evt == ChannelInputShutdownReadComplete.INSTANCE) {
			if (log.isDebugEnabled()) {
				log.debug(format(ctx.channel(), "Remote peer sent WRITE_FIN."));
			}
			ctx.channel().config().setAutoRead(true);
			QuicStreamOperations.callTerminate(ctx.channel());
		}
		ctx.fireUserEventTriggered(evt);
	}
}
