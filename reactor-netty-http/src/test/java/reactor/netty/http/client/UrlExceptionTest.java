/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpResponseStatus;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;

class UrlExceptionTest {

	@Test
	void urlExceptionTest() {
		HttpClient.create()
				.doOnError((httpClientRequest, throwable) -> {

				}, (httpClientResponse, throwable) -> {

				})
				.request(HttpMethod.GET)
				.uri(Mono.error(new IllegalArgumentException("URL cannot be resolved")))
				.responseSingle((httpClientResponse, byteBufMono) -> {
					HttpResponseStatus status = httpClientResponse.status();
					if (status.code() != 200) {
						return Mono.error(new IllegalStateException(status.toString()));
					}
					return byteBufMono.asString();
				})

				.as(StepVerifier::create)
				.expectErrorMatches(t -> t instanceof IllegalArgumentException &&
						"URL cannot be resolved".equals(t.getMessage()))
				.verify(Duration.ofSeconds(5));
	}
}
