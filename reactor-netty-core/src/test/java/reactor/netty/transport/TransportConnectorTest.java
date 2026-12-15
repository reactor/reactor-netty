/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.transport;

import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import org.junit.jupiter.api.Test;
import reactor.netty.tcp.TcpClient;
import reactor.netty.tcp.TcpClientConfig;

import java.net.InetSocketAddress;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransportConnectorTest {

	@Test
	@SuppressWarnings("FutureReturnValueIgnored")
	void bind_whenBindException_thenChannelIsUnregistered() {
		final TcpClientConfig transportConfig = TcpClient.newConnection().configuration();
		final Channel channel1 = TransportConnector.bind(
				transportConfig,
				new RecordingChannelInitializer(),
				new InetSocketAddress("localhost", 0),
				false).block(Duration.ofSeconds(5));
		final RecordingChannelInitializer channelInitializer = new RecordingChannelInitializer();
		assertThatThrownBy(() -> TransportConnector.bind(
				transportConfig,
				channelInitializer,
				new InetSocketAddress("localhost", ((InetSocketAddress) channel1.localAddress()).getPort()),
				false).block(Duration.ofSeconds(5)));
		final Channel channel2 = channelInitializer.channel;
		assertThat(channel1.isRegistered()).isTrue();
		assertThat(channel2.isRegistered()).isFalse();
		channel1.close();
	}

	private static class RecordingChannelInitializer extends ChannelInitializer<Channel> {
		@SuppressWarnings("NullAway")
		// Deliberately suppress "NullAway"
		// channel is lazy initialization
		Channel channel;
		@Override
		protected void initChannel(final Channel ch) {
			channel = ch;
		}
	}
}