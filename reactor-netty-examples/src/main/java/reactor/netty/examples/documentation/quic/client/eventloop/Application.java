/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.quic.client.eventloop;

// tag::snippet-application[]
import reactor.netty.Connection;
import reactor.netty.quic.QuicClient;
import reactor.netty.resources.LoopResources;

public class Application {

	public static void main(String[] args) {
		LoopResources loop = LoopResources.create("event-loop", 1, 4, true);
		Connection connection =
				QuicClient.create()
				          .runOn(loop)
				          .connectNow();

		connection.onDispose()
		          .block();
	}
}
// end::snippet-application[]