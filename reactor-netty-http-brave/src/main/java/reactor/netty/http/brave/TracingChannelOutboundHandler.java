/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.brave;

import brave.Span;
import brave.propagation.CurrentTraceContext;
import brave.propagation.CurrentTraceContext.Scope;
import brave.propagation.TraceContext;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import reactor.netty.NettyPipeline;
import reactor.netty.channel.ChannelOperations;
import reactor.netty.http.client.HttpClientRequest;

import static reactor.netty.http.brave.ReactorNettyHttpTracing.SPAN_ATTR_KEY;

/**
 * {@link io.netty.channel.ChannelOutboundHandler} to set the {@link Scope}.
 *
 * @author Violeta Georgieva
 * @since 1.0.6
 */
final class TracingChannelOutboundHandler extends ChannelOutboundHandlerAdapter {
	static final String NAME = NettyPipeline.RIGHT + "tracingChannelOutboundHandler";

	final CurrentTraceContext currentTraceContext;

	TracingChannelOutboundHandler(CurrentTraceContext currentTraceContext) {
		this.currentTraceContext = currentTraceContext;
	}

	@Override
	@SuppressWarnings("try")
	public void flush(ChannelHandlerContext ctx) {
		Span span = ctx.channel().attr(SPAN_ATTR_KEY).get();
		if (span != null) {
			try (Scope scope = currentTraceContext.maybeScope(span.context())) {
				ctx.flush();
			}
			return;
		}
		else {
			ChannelOperations<?, ?> ops = ChannelOperations.get(ctx.channel());
			if (ops instanceof HttpClientRequest) {
				TraceContext parent = ((HttpClientRequest) ops).currentContextView().getOrDefault(TraceContext.class, null);
				if (parent != null) {
					try (Scope scope = currentTraceContext.maybeScope(parent)) {
						ctx.flush();
					}
					return;
				}
			}
		}

		ctx.flush();
	}

	@Override
	@SuppressWarnings({"FutureReturnValueIgnored", "try"})
	public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) {
		Span span = ctx.channel().attr(SPAN_ATTR_KEY).get();
		if (span != null) {
			try (Scope scope = currentTraceContext.maybeScope(span.context())) {
				//"FutureReturnValueIgnored" this is deliberate
				ctx.write(msg, promise);
			}
			return;
		}
		else {
			ChannelOperations<?, ?> ops = ChannelOperations.get(ctx.channel());
			if (ops instanceof HttpClientRequest) {
				TraceContext parent = ((HttpClientRequest) ops).currentContextView().getOrDefault(TraceContext.class, null);
				if (parent != null) {
					try (Scope scope = currentTraceContext.maybeScope(parent)) {
						//"FutureReturnValueIgnored" this is deliberate
						ctx.write(msg, promise);
					}
					return;
				}
			}
		}

		//"FutureReturnValueIgnored" this is deliberate
		ctx.write(msg, promise);
	}

	@Override
	public boolean isSharable() {
		return true;
	}
}
