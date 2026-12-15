/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.tcp.server.address;

// tag::snippet-application[]
import reactor.netty.DisposableServer;
import reactor.netty.tcp.TcpServer;

public class Application {

	public static void main(String[] args) {
		DisposableServer server =
				TcpServer.create()
				         .host("localhost") //<1>
				         .port(8080)        //<2>
				         .bindNow();

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]
