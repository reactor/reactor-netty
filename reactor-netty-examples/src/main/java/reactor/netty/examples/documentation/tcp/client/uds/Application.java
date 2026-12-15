/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.tcp.client.uds;

// tag::snippet-application[]
import io.netty.channel.unix.DomainSocketAddress;
import reactor.netty.Connection;
import reactor.netty.tcp.TcpClient;

//import java.net.UnixDomainSocketAddress;

public class Application {

	public static void main(String[] args) {
		Connection connection =
				TcpClient.create()
				         // The configuration below is available only when Epoll/KQueue transport is used
				         .remoteAddress(() -> new DomainSocketAddress("/tmp/test.sock")) //<1>
				         // The configuration below is available only when NIO transport is used with Java 17+
				         //.remoteAddress(() -> UnixDomainSocketAddress.of("/tmp/test.sock"))
				         .connectNow();

		connection.onDispose()
		          .block();
	}
}
// end::snippet-application[]
