/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.netty.BaseHttpTest;
import reactor.netty.http.client.HttpClient;
import reactor.test.StepVerifier;

/**
 * This test class verifies HTTP errors.
 *
 * @author tokuhirom
 */
class HttpErrorTests extends BaseHttpTest {

	@Test
	void test() {
		disposableServer = createServer()
		                              .route(httpServerRoutes -> httpServerRoutes.get(
				                                "/",
				                                (httpServerRequest, httpServerResponse) ->
					                                httpServerResponse.sendString(
							                                Mono.error(new IllegalArgumentException("test")))))
		                                    .bindNow(Duration.ofSeconds(30));

		HttpClient client = createClient(disposableServer.port());

		StepVerifier.create(client.get()
		                             .uri("/")
		                             .responseContent()
		                             .asString(StandardCharsets.UTF_8)
		                             .collectList())
		            .expectNextMatches(List::isEmpty)
		            .expectComplete()
		            .verify(Duration.ofSeconds(5));
	}
}