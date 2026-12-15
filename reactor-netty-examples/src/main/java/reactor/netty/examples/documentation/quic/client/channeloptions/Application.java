/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.quic.client.channeloptions;

// tag::snippet-application[]
import io.netty.channel.ChannelOption;
import io.netty.handler.codec.quic.QLogConfiguration;
import io.netty.handler.codec.quic.QuicChannelOption;
import reactor.netty.Connection;
import reactor.netty.quic.QuicClient;

public class Application {

	public static void main(String[] args) throws InterruptedException {
		Connection connection =
				QuicClient.create()
				          .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10000)             //<1>
				          .option(QuicChannelOption.QLOG,
				              new QLogConfiguration("path", "logTitle", "logDescription")) //<2>
				          .connectNow();

		connection.onDispose()
		          .block();
	}
}
// end::snippet-application[]