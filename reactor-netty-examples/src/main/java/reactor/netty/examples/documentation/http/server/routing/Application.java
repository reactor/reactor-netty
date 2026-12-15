/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.server.routing;

// tag::snippet-application[]
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;

public class Application {

	public static void main(String[] args) {
		DisposableServer server =
				HttpServer.create()
				          .route(routes ->
				              routes.get("/hello",        //<1>
				                        (request, response) -> response.sendString(Mono.just("Hello World!")))
				                    .post("/echo",        //<2>
				                        (request, response) -> response.send(request.receive().retain()))
				                    .get("/path/{param}", //<3>
				                        (request, response) -> response.sendString(Mono.just(request.param("param"))))
				                    .ws("/ws",            //<4>
				                        (wsInbound, wsOutbound) -> wsOutbound.send(wsInbound.receive().retain())))
				          .bindNow();

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]
