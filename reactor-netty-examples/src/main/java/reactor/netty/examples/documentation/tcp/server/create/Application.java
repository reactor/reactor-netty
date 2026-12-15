/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.tcp.server.create;

// tag::snippet-application[]
import reactor.netty.DisposableServer;
import reactor.netty.tcp.TcpServer;

public class Application {

	public static void main(String[] args) {
		DisposableServer server =
				TcpServer.create()   //<1>
				         .bindNow(); //<2>

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]
