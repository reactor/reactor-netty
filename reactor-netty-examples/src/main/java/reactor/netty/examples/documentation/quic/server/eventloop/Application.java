/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.quic.server.eventloop;

// tag::snippet-application[]
import reactor.netty.Connection;
import reactor.netty.quic.QuicServer;
import reactor.netty.resources.LoopResources;

public class Application {

	public static void main(String[] args) throws Exception {
		LoopResources loop = LoopResources.create("event-loop", 1, 4, true);
		Connection server =
				QuicServer.create()
				          .runOn(loop)
				          .bindNow();

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]