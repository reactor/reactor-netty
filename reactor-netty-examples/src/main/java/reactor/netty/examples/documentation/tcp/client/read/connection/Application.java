/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.tcp.client.read.connection;

// tag::snippet-application[]
import reactor.netty.Connection;
import reactor.netty.tcp.TcpClient;

public class Application {

	public static void main(String[] args) {
		Connection connection =
				TcpClient.create()
				         .host("example.com")
				         .port(80)
				         .connectNow();

		connection.inbound()
		          .receive() //<1>
		          .then()
		          .subscribe();

		connection.onDispose()
		          .block();
	}
}
// end::snippet-application[]
