/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.uds;

// tag::snippet-application[]
import io.netty.channel.unix.DomainSocketAddress;
import reactor.netty.http.client.HttpClient;

//import java.net.UnixDomainSocketAddress;

public class Application {

	public static void main(String[] args) {
		HttpClient client =
				HttpClient.create()
				          // The configuration below is available only when NIO transport is used with Java 17+
				          //.remoteAddress(() -> UnixDomainSocketAddress.of("/tmp/test.sock"));
				          // The configuration below is available only when Epoll/KQueue transport is used
				          .remoteAddress(() -> new DomainSocketAddress("/tmp/test.sock")); //<1>

		client.get()
		      .uri("/")
		      .response()
		      .block();
	}
}
// end::snippet-application[]
