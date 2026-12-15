/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.server.errorLog;

// tag::snippet-application[]
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;
import reactor.netty.http.server.logging.error.ErrorLogFactory;

public class FilterLogErrorApplication {

	public static void main(String[] args) {
		DisposableServer server =
				HttpServer.create()
				          .errorLog(true, ErrorLogFactory.createFilter(p -> p.cause() instanceof RuntimeException))
				          .bindNow();

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]
