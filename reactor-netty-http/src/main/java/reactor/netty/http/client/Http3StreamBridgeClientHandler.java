/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.handler.codec.http.DefaultHttpContent;
import io.netty.handler.codec.http.LastHttpContent;
import io.netty.handler.codec.http3.Http3FrameToHttpObjectCodec;
import io.netty.handler.codec.quic.QuicStreamChannel;

/**
 * This handler is intended to work together with {@link Http3FrameToHttpObjectCodec}
 * it converts the outgoing messages into objects expected by
 * {@link Http3FrameToHttpObjectCodec}.
 *
 * @author Violeta Georgieva
 * @since 1.2.0
 */
final class Http3StreamBridgeClientHandler extends ChannelOutboundHandlerAdapter {

	@Override
	@SuppressWarnings("FutureReturnValueIgnored")
	public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) {
		if (msg instanceof ByteBuf) {
			//"FutureReturnValueIgnored" this is deliberate
			ctx.write(new DefaultHttpContent((ByteBuf) msg), promise);
		}
		else {
			ChannelFuture f = ctx.write(msg, promise);
			if (msg instanceof LastHttpContent) {
				f.addListener(QuicStreamChannel.SHUTDOWN_OUTPUT);
			}
		}
	}

	@Override
	public boolean isSharable() {
		return true;
	}
}
