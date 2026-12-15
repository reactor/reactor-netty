/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.udp.client.create;

// tag::snippet-application[]
import reactor.netty.Connection;
import reactor.netty.udp.UdpClient;
import java.time.Duration;

public class Application {

	public static void main(String[] args) {
		Connection connection =
				UdpClient.create()                            //<1>
				         .connectNow(Duration.ofSeconds(30)); //<2>

		connection.onDispose()
		          .block();
	}
}
// end::snippet-application[]
