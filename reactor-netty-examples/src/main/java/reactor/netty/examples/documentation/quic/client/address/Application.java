/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.quic.client.address;

// tag::snippet-application[]
import reactor.netty.Connection;
import reactor.netty.quic.QuicClient;

import java.net.InetSocketAddress;

public class Application {

	public static void main(String[] args) {
		Connection connection =
				QuicClient.create()
				          .remoteAddress(() -> new InetSocketAddress("127.0.0.1", 8080)) //<1>
				          .connectNow();

		connection.onDispose()
		          .block();
	}
}
// end::snippet-application[]