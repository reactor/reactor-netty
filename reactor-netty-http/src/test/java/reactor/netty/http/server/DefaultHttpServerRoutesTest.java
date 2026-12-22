/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import io.netty.handler.codec.http.HttpMethod;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.reactivestreams.Publisher;
import org.reactivestreams.Subscriber;
import org.reactivestreams.Subscription;
import reactor.core.publisher.Mono;
import reactor.netty.NettyOutbound;
import reactor.test.StepVerifier;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link DefaultHttpServerRoutes}.
 *
 * @author Sascha Dais
 * @since 1.0.8
 */
class DefaultHttpServerRoutesTest {

	@Test
	void directoryRouteTest() throws URISyntaxException {

		HttpServerRequest request = Mockito.mock(HttpServerRequest.class);

		Mockito.when(request.paramsResolver(Mockito.any())).thenReturn(request);
		Mockito.when(request.uri()).thenReturn("/test");
		Mockito.when(request.method()).thenReturn(HttpMethod.GET);

		Subscription subscription = Mockito.mock(Subscription.class);

		NettyOutbound outbound = Mockito.mock(NettyOutbound.class);
		Mockito.doAnswer(invocation -> {
			Subscriber<Void> subscriber = invocation.getArgument(0);
			subscriber.onSubscribe(subscription);
			subscriber.onNext(null);
			subscriber.onComplete();
			return null;
		}).when(outbound).subscribe(Mockito.any());
		HttpServerResponse response = Mockito.mock(HttpServerResponse.class);

		Mockito.when(response.sendFile(Mockito.any())).thenReturn(outbound);

		Path resource = Paths.get(getClass().getResource("/public").toURI());

		DefaultHttpServerRoutes routes = new DefaultHttpServerRoutes();

		HttpServerRoutes route = routes.directory("/test", resource);
		Publisher<Void> publisher = route.apply(request, response);

		assertThat(publisher).isNotNull();

		StepVerifier.create(publisher)
				.expectNextMatches(p -> true)
				.expectComplete()
				.verify(Duration.ofMillis(200));

	}

	@Test
	void queryRouteTest() {
		HttpServerRequest request = Mockito.mock(HttpServerRequest.class);
		HttpServerResponse response = Mockito.mock(HttpServerResponse.class);
		AtomicReference<Map<String, String>> params = new AtomicReference<>();
		AtomicBoolean handlerInvoked = new AtomicBoolean();

		Mockito.when(request.uri()).thenReturn("/test/123");
		Mockito.when(request.method()).thenReturn(HttpMethod.QUERY);
		Mockito.when(request.paramsResolver(Mockito.any()))
		       .thenAnswer(invocation -> {
			       @SuppressWarnings("unchecked")
			       java.util.function.Function<? super String, Map<String, String>> resolver = invocation.getArgument(0);
			       params.set(resolver.apply("/test/123"));
			       return request;
		       });

		DefaultHttpServerRoutes routes = new DefaultHttpServerRoutes();
		Publisher<Void> publisher = routes.query("/test/{id}", (req, res) -> {
			handlerInvoked.set(true);
			assertThat(params.get()).containsEntry("id", "123");
			return Mono.empty();
		}).apply(request, response);

		StepVerifier.create(publisher).verifyComplete();
		assertThat(handlerInvoked).isTrue();
	}

	@Test
	void queryRouteDoesNotMatchOtherMethods() {
		HttpServerRequest request = Mockito.mock(HttpServerRequest.class);
		HttpServerResponse response = Mockito.mock(HttpServerResponse.class);
		AtomicBoolean handlerInvoked = new AtomicBoolean();

		Mockito.when(request.uri()).thenReturn("/test/123");
		Mockito.when(request.method()).thenReturn(HttpMethod.GET);
		Mockito.when(response.sendNotFound()).thenReturn(Mono.empty());

		DefaultHttpServerRoutes routes = new DefaultHttpServerRoutes();
		Publisher<Void> publisher = routes.query("/test/{id}", (req, res) -> {
			handlerInvoked.set(true);
			return Mono.empty();
		}).apply(request, response);

		StepVerifier.create(publisher).verifyComplete();
		assertThat(handlerInvoked).isFalse();
	}
}