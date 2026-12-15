/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.liveness;

import io.netty.handler.codec.http.HttpHeaders;
import reactor.core.publisher.Mono;
import reactor.netty.http.HttpProtocol;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;
import reactor.util.function.Tuple2;

import java.time.Duration;

// tag::snippet-application[]
public class Application {

	public static void main(String[] args) {
		ConnectionProvider provider =
				ConnectionProvider.builder("liveness")
				                  .maxIdleTime(Duration.ofSeconds(2))                              //<1>
				                  .build();

		HttpClient client =
				HttpClient.create(provider)
				          .protocol(HttpProtocol.H2)
				          .secure()
				          .http2Settings(builder -> builder.pingAckTimeout(Duration.ofMillis(600)) //<2>
				                                           .pingAckDropThreshold(2));              //<3>

		Tuple2<String, HttpHeaders> response =
				client.get()
				      .uri("https://example.com/")
				      .responseSingle((res, bytes) -> bytes.asString()
				                                           .zipWith(Mono.just(res.responseHeaders())))
				      .block();

		System.out.println("Used stream ID: " + response.getT2().get("x-http2-stream-id"));
		System.out.println("Response: " + response.getT1());
	}
}
// end::snippet-application[]
