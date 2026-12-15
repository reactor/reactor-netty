/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.brave;

import brave.propagation.CurrentTraceContext;
import io.netty.channel.Channel;
import org.jspecify.annotations.Nullable;
import reactor.netty.ChannelPipelineConfigurer;
import reactor.netty.Connection;
import reactor.netty.ConnectionObserver;

import java.net.SocketAddress;

/**
 * {@link ChannelPipelineConfigurer} to extend the channel pipeline with
 * {@link TracingChannelInboundHandler} and {@link TracingChannelOutboundHandler}.
 *
 * @author Violeta Georgieva
 * @since 1.0.6
 */
final class TracingChannelPipelineConfigurer implements ChannelPipelineConfigurer {
	final TracingChannelInboundHandler inboundHandler;
	final TracingChannelOutboundHandler outboundHandler;

	TracingChannelPipelineConfigurer(CurrentTraceContext currentTraceContext) {
		this.inboundHandler = new TracingChannelInboundHandler(currentTraceContext);
		this.outboundHandler = new TracingChannelOutboundHandler(currentTraceContext);
	}

	@Override
	public void onChannelInit(ConnectionObserver connectionObserver, Channel channel, @Nullable SocketAddress socketAddress) {
		Connection.from(channel)
		          .addHandlerFirst(TracingChannelInboundHandler.NAME, inboundHandler)
		          .addHandlerLast(TracingChannelOutboundHandler.NAME, outboundHandler);
	}
}
