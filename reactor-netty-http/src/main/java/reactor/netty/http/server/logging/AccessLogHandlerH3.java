/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http3.Http3DataFrame;
import io.netty.handler.codec.http3.Http3HeadersFrame;
import io.netty.handler.codec.quic.QuicChannel;
import org.jspecify.annotations.Nullable;
import reactor.netty.channel.ChannelOperations;
import reactor.netty.http.server.HttpServerInfos;

import java.util.function.Function;

final class AccessLogHandlerH3 extends BaseAccessLogHandler {

	@SuppressWarnings("NullAway")
	// Deliberately suppress "NullAway"
	// This is a lazy initialization
	AccessLogArgProviderH3 accessLogArgProvider;

	AccessLogHandlerH3(@Nullable Function<AccessLogArgProvider, @Nullable AccessLog> accessLog) {
		super(accessLog);
	}

	@Override
	public void channelRead(ChannelHandlerContext ctx, Object msg) {
		if (msg instanceof Http3HeadersFrame) {
			Http3HeadersFrame requestHeaders = (Http3HeadersFrame) msg;

			if (accessLogArgProvider == null) {
				accessLogArgProvider = new AccessLogArgProviderH3(ctx.channel().parent() instanceof QuicChannel ?
						((QuicChannel) ctx.channel().parent()).remoteSocketAddress() : null);
			}
			accessLogArgProvider.requestHeaders(requestHeaders);

			ctx.channel()
			   .closeFuture()
			   .addListener(f -> {
			       AccessLog log = accessLog.apply(accessLogArgProvider);
			       if (log != null) {
			           log.log();
			       }
			       accessLogArgProvider.clear();
			   });
		}
		ctx.fireChannelRead(msg);
	}

	@Override
	@SuppressWarnings("FutureReturnValueIgnored")
	public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) {
		if (msg instanceof Http3HeadersFrame) {
			Http3HeadersFrame responseHeaders = (Http3HeadersFrame) msg;

			if (HttpResponseStatus.CONTINUE.codeAsText().contentEquals(responseHeaders.headers().status())) {
				//"FutureReturnValueIgnored" this is deliberate
				ctx.write(msg, promise);
				return;
			}

			accessLogArgProvider.responseHeaders(responseHeaders)
					.chunked(true);

			ChannelOperations<?, ?> ops = ChannelOperations.get(ctx.channel());
			if (ops instanceof HttpServerInfos) {
				applyServerInfos(accessLogArgProvider, (HttpServerInfos) ops);
			}
		}
		if (msg instanceof Http3DataFrame) {
			Http3DataFrame data = (Http3DataFrame) msg;

			accessLogArgProvider.increaseContentLength(data.content().readableBytes());
		}

		//"FutureReturnValueIgnored" this is deliberate
		ctx.write(msg, promise);
	}
}
