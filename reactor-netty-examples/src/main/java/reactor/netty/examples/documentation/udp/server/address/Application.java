/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.udp.server.address;

// tag::snippet-application[]
import reactor.netty.Connection;
import reactor.netty.udp.UdpServer;
import java.time.Duration;

public class Application {

	public static void main(String[] args) {
		Connection server =
				UdpServer.create()
				         .host("localhost") //<1>
				         .port(8080)        //<2>
				         .bindNow(Duration.ofSeconds(30));

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]
