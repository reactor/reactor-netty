/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.tcp.server.address;

// tag::snippet-application[]
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.tcp.TcpServer;

public class MultiAddressApplication {

	public static void main(String[] args) {
		TcpServer tcpServer = TcpServer.create();
		DisposableServer server1 = tcpServer
				.host("localhost") //<1>
				.port(8080)        //<2>
				.bindNow();

		DisposableServer server2 = tcpServer
				.host("0.0.0.0") //<3>
				.port(8081)      //<4>
				.bindNow();

		Mono.when(server1.onDispose(), server2.onDispose())
				.block();
	}
}
// end::snippet-application[]
