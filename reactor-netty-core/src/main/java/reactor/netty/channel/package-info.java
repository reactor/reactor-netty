/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */

/**
 * Netty &lt;-&gt; Reactive Streams bridge via channel handler.
 * <p>
 * {@link reactor.netty.channel.ChannelOperations} will be exposed as the user edge API
 * and extended by various protocols such as HTTP. It will convert incoming read into
 * {@link reactor.netty.NettyInbound#receive()} and apply read backpressure.
 * <p>
 * {@link reactor.netty.channel.ChannelOperationsHandler} will tail the
 * channel pipeline and convert {@link org.reactivestreams.Publisher} to outgoing write.
 */
@NullMarked
package reactor.netty.channel;

import org.jspecify.annotations.NullMarked;