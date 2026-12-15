/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.quic.server.lifecycle;

// tag::snippet-application[]
import reactor.netty.Connection;
import reactor.netty.quic.QuicServer;

public class Application {

	public static void main(String[] args) throws Exception {
		Connection server =
				QuicServer.create()
				          .doOnBound(connection -> System.out.println("Bound!"))                   //<1>
				          .doOnConnection(quicConnection -> System.out.println("New connection!")) //<2>
				          .bindNow();

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]