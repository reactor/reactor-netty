/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.server.create;

// tag::snippet-application[]
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;

public class Application {

	public static void main(String[] args) {
		DisposableServer server =
				HttpServer.create()   //<1>
				          .bindNow(); //<2>

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]
