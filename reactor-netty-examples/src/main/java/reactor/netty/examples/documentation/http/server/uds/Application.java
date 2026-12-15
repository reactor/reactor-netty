/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.server.uds;

// tag::snippet-application[]
import io.netty.channel.unix.DomainSocketAddress;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;

//import java.net.UnixDomainSocketAddress;

public class Application {

	public static void main(String[] args) {
		DisposableServer server =
				HttpServer.create()
				          // The configuration below is available only when Epoll/KQueue transport is used
				          .bindAddress(() -> new DomainSocketAddress("/tmp/test.sock")) //<1>
				          // The configuration below is available only when NIO transport is used with Java 17+
				          //.bindAddress(() -> UnixDomainSocketAddress.of("/tmp/test.sock"))
				          .bindNow();

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]
