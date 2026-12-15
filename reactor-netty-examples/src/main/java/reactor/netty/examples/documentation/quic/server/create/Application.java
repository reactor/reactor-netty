/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.quic.server.create;

// tag::snippet-application[]
import reactor.netty.Connection;
import reactor.netty.quic.QuicServer;

import java.time.Duration;

public class Application {

	public static void main(String[] args) {
		Connection server =
				QuicServer.create()                         //<1>
				          .bindNow(Duration.ofSeconds(30)); //<2>

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]