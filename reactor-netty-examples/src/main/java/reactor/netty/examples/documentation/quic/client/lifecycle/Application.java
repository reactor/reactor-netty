/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.quic.client.lifecycle;

// tag::snippet-application[]
import reactor.netty.Connection;
import reactor.netty.quic.QuicClient;

public class Application {

	public static void main(String[] args) throws InterruptedException {
		Connection connection =
				QuicClient.create()
				          .doOnConnected(quicConnection -> System.out.println("Connected!")) //<1>
				          .connectNow();

		connection.onDispose()
		          .block();
	}
}
// end::snippet-application[]