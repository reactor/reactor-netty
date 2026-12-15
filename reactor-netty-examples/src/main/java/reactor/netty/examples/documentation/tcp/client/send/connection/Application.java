/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.tcp.client.send.connection;

// tag::snippet-application[]
import reactor.core.publisher.Mono;
import reactor.netty.Connection;
import reactor.netty.tcp.TcpClient;

public class Application {

	public static void main(String[] args) {
		Connection connection =
				TcpClient.create()
				         .host("example.com")
				         .port(80)
				         .connectNow();

		connection.outbound()
		          .sendString(Mono.just("hello 1")) //<1>
		          .then()
		          .subscribe();

		connection.outbound()
		          .sendString(Mono.just("hello 2")) //<2>
		          .then()
		          .subscribe(null, null, connection::dispose); //<3>

		connection.onDispose()
		          .block();
	}
}
// end::snippet-application[]
