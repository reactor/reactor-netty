/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.server.address;

// tag::snippet-application[]
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;

public class MultiAddressApplication {
	public static void main(String[] args) {
		HttpServer httpServer = HttpServer.create();
		DisposableServer server1 = httpServer
				.host("localhost") //<1>
				.port(8080)        //<2>
				.bindNow();

		DisposableServer server2 = httpServer
				.host("0.0.0.0") //<3>
				.port(8081)      //<4>
				.bindNow();

		Mono.when(server1.onDispose(), server2.onDispose())
				.block();
	}
}
// end::snippet-application[]
