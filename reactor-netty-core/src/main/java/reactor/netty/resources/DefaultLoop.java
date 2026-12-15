/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.resources;

import java.util.concurrent.ThreadFactory;

import io.netty.channel.Channel;
import io.netty.channel.EventLoopGroup;

/**
 * An {@link EventLoopGroup} with associated {@link io.netty.channel.Channel} factory.
 *
 * @author Violeta Georgieva
 */
interface DefaultLoop {

	<CHANNEL extends Channel> CHANNEL getChannel(Class<CHANNEL> channelClass);

	<CHANNEL extends Channel> Class<? extends CHANNEL> getChannelClass(Class<CHANNEL> channelClass);

	String getName();

	EventLoopGroup newEventLoopGroup(int threads, ThreadFactory factory);

	boolean supportGroup(EventLoopGroup group);
}
