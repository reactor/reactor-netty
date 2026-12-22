/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http;

import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http2.DefaultHttp2SettingsFrame;
import io.netty.handler.codec.http2.Http2Connection;
import io.netty.handler.codec.http2.Http2FrameCodec;
import io.netty.handler.codec.http2.Http2Settings;
import io.netty.handler.codec.http2.Http2SettingsFrame;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import io.netty.pkitesting.CertificateBuilder;
import io.netty.pkitesting.X509Bundle;
import java.util.ArrayList;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Signal;
import reactor.core.publisher.Sinks;
import reactor.core.scheduler.Schedulers;
import reactor.netty.BaseHttpTest;
import reactor.netty.ByteBufFlux;
import reactor.netty.Connection;
import reactor.netty.NettyPipeline;
import reactor.netty.http.client.HttpClient;
import reactor.netty.http.server.HttpServer;
import reactor.netty.internal.shaded.reactor.pool.PoolAcquireTimeoutException;
import reactor.netty.resources.ConnectionProvider;
import reactor.netty.tcp.SslProvider;
import reactor.netty.tcp.SslProvider.ProtocolSslContextSpec;
import reactor.test.StepVerifier;
import reactor.util.function.Tuple2;

import java.lang.reflect.Field;
import java.nio.charset.Charset;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static reactor.netty.ConnectionObserver.State.CONFIGURED;

/**
 * Holds HTTP/2 specific tests.
 *
 * @author Violeta Georgieva
 * @author raccoonback
 * @since 1.0.0
 */
class Http2Tests extends BaseHttpTest {
	private static final String H2_WITHOUT_TLS_SERVER = "Configured H2 protocol without TLS. Use" +
			" a Clear-Text H2 protocol via HttpServer#protocol or configure TLS" +
			" via HttpServer#secure";
	private static final String H2C_WITH_TLS_SERVER = "Configured H2 Clear-Text protocol with TLS. Use" +
			" the non Clear-Text H2 protocol via HttpServer#protocol or disable TLS" +
			" via HttpServer#noSSL())";
	private static final String H2_WITHOUT_TLS_CLIENT = "Configured H2 protocol without TLS. Use H2 Clear-Text " +
			"protocol via HttpClient#protocol or configure TLS via HttpClient#secure";
	private static final String H2C_WITH_TLS_CLIENT = "Configured H2 Clear-Text protocol with TLS. " +
			"Use the non Clear-Text H2 protocol via HttpClient#protocol or disable TLS " +
			"via HttpClient#noSSL()";

	static X509Bundle ssc;

	@BeforeAll
	static void createSelfSignedCertificate() throws Exception {
		ssc = new CertificateBuilder().subject("CN=localhost").setIsCertificateAuthority(true).buildSelfSigned();
	}

	@Test
	void testHttpNoSslH2Fails() {
		createServer()
		          .protocol(HttpProtocol.H2)
		          .handle((req, res) -> res.sendString(Mono.just("Hello")))
		          .bind()
		          .as(StepVerifier::create)
		          .verifyErrorMessage(H2_WITHOUT_TLS_SERVER);
	}

	@Test
	@SuppressWarnings("deprecation")
	void testHttpSslH2CFails() throws Exception {
		Http2SslContextSpec serverOptions = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());

		createServer()
		          .protocol(HttpProtocol.H2C)
		          .secure(ssl -> ssl.sslContext(serverOptions))
		          .handle((req, res) -> res.sendString(Mono.just("Hello")))
		          .bind()
		          .as(StepVerifier::create)
		          .verifyErrorMessage(H2C_WITH_TLS_SERVER);
	}

	@Test
	void testCustomConnectionProvider() {
		disposableServer =
				createServer()
				          .protocol(HttpProtocol.H2C)
				          .route(routes ->
				              routes.post("/echo", (req, res) -> res.send(req.receive().retain())))
				          .bindNow();

		ConnectionProvider provider = ConnectionProvider.create("testCustomConnectionProvider", 1);
		String response =
				createClient(provider, disposableServer.port())
				          .protocol(HttpProtocol.H2C)
				          .post()
				          .uri("/echo")
				          .send(ByteBufFlux.fromString(Mono.just("testCustomConnectionProvider")))
				          .responseContent()
				          .aggregate()
				          .asString()
				          .block(Duration.ofSeconds(30));

		assertThat(response).isEqualTo("testCustomConnectionProvider");

		provider.disposeLater()
		        .block(Duration.ofSeconds(30));
	}

	@Test
	void testIssue1071MaxContentLengthSpecified() {
		doTestIssue1071(1024, "doTestIssue1071", 200);
	}

	@Test
	void testIssue1071MaxContentLengthNotSpecified() {
		doTestIssue1071(0, "NO RESPONSE", 413);
	}

	private void doTestIssue1071(int length, String expectedResponse, int expectedCode) {
		disposableServer =
				createServer()
				          .protocol(HttpProtocol.H2C, HttpProtocol.HTTP11)
				          .route(routes ->
				              routes.post("/echo", (request, response) -> response.send(request.receive().retain())))
				          .httpRequestDecoder(spec -> spec.h2cMaxContentLength(length))
				          .bindNow();

		Tuple2<String, Integer> response =
				createClient(disposableServer.port())
				          .protocol(HttpProtocol.H2C, HttpProtocol.HTTP11)
				          .post()
				          .uri("/echo")
				          .send(ByteBufFlux.fromString(Mono.just("doTestIssue1071")))
				          .responseSingle((res, bytes) -> bytes.asString().defaultIfEmpty("NO RESPONSE").zipWith(Mono.just(res.status().code())))
				          .block(Duration.ofSeconds(30));

		assertThat(response).isNotNull();
		assertThat(response.getT1()).isEqualTo(expectedResponse);
		assertThat(response.getT2()).isEqualTo(expectedCode);
	}

	@Test
	void testMaxActiveStreams_1_CustomPool() throws Exception {
		doTestMaxActiveStreams_1_CustomPool(null);
	}

	@Test
	void testMaxActiveStreams_1_CustomPool_Custom_AcquireTimer() throws Exception {
		CountDownLatch latch = new CountDownLatch(1);
		BiFunction<Runnable, Duration, Disposable> timer = (r, d) -> {
			Runnable wrapped = () -> {
				r.run();
				latch.countDown();
			};
			return Schedulers.single().schedule(wrapped, d.toNanos(), TimeUnit.NANOSECONDS);
		};
		doTestMaxActiveStreams_1_CustomPool(timer);
		assertThat(latch.await(10, TimeUnit.SECONDS)).isTrue();
	}

	void doTestMaxActiveStreams_1_CustomPool(@Nullable BiFunction<Runnable, Duration, Disposable> pendingAcquireTimer) throws Exception {
		ConnectionProvider.Builder builder =
				ConnectionProvider.builder("testMaxActiveStreams_1_CustomPool")
				                  .maxConnections(1)
				                  .pendingAcquireTimeout(Duration.ofMillis(10)); // the default is 45s
		if (pendingAcquireTimer != null) {
			builder = builder.pendingAcquireTimer(pendingAcquireTimer);
		}
		ConnectionProvider provider = builder.build();
		doTestMaxActiveStreams(HttpClient.create(provider), 1, 1, 1);
		provider.disposeLater()
		        .block(Duration.ofSeconds(5));
	}

	@Test
	void testMaxActiveStreams_2_DefaultPool() throws Exception {
		doTestMaxActiveStreams(HttpClient.create(), 2, 2, 0);
	}

	@Test
	void testMaxActiveStreams_2_CustomPool() throws Exception {
		ConnectionProvider provider = ConnectionProvider.create("testMaxActiveStreams_2", 1);
		doTestMaxActiveStreams(HttpClient.create(provider), 2, 2, 0);
		provider.disposeLater()
		        .block(Duration.ofSeconds(5));
	}

	@Test
	void testMaxActiveStreams_2_NoPool() throws Exception {
		doTestMaxActiveStreams(HttpClient.newConnection(), 2, 2, 0);
	}

	void doTestMaxActiveStreams(HttpClient baseClient, int maxActiveStreams, int expectedOnNext, int expectedOnError) throws Exception {
		doTestMaxActiveStreams(baseClient, maxActiveStreams, 256, 32, expectedOnNext, expectedOnError);
	}

	@SuppressWarnings("deprecation")
	void doTestMaxActiveStreams(HttpClient baseClient, int maxActiveStreams, int concurrency, int prefetch, int expectedOnNext, int expectedOnError) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
		disposableServer =
				createServer()
				          .protocol(HttpProtocol.H2)
				          .secure(spec -> spec.sslContext(serverCtx))
				          .route(routes ->
				              routes.post("/echo", (req, res) -> res.send(req.receive()
				                                                             .aggregate()
				                                                             .retain()
				                                                             .delayElement(Duration.ofMillis(100)))))
				          .http2Settings(setting -> setting.maxConcurrentStreams(maxActiveStreams))
				          .bindNow();

		HttpClient client =
				baseClient.port(disposableServer.port())
				          .protocol(HttpProtocol.H2)
				          .secure(spec -> spec.sslContext(clientCtx))
				          .wiretap(true);

		CountDownLatch latch = new CountDownLatch(1);
		List<? extends Signal<? extends String>> list =
				Flux.range(0, 2)
				    .flatMapDelayError(i ->
				            client.post()
				                  .uri("/echo")
				                  .send(ByteBufFlux.fromString(Mono.just("doTestMaxActiveStreams")))
				                  .responseContent()
				                  .aggregate()
				                  .asString()
				                  .materialize(),
				            concurrency, prefetch)
				    .collectList()
				    .doFinally(fin -> latch.countDown())
				    .block(Duration.ofSeconds(30));

		assertThat(latch.await(30, TimeUnit.SECONDS)).as("latch 30s").isTrue();

		assertThat(list).isNotNull().hasSize(2);

		int onNext = 0;
		int onError = 0;
		String msg = "Pool#acquire(Duration) has been pending for more than the configured timeout of 10ms";
		for (int i = 0; i < 2; i++) {
			Signal<? extends String> signal = list.get(i);
			if (signal.isOnNext()) {
				onNext++;
			}
			else if (signal.getThrowable() instanceof PoolAcquireTimeoutException &&
					signal.getThrowable().getMessage() != null &&
					signal.getThrowable().getMessage().contains(msg)) {
				onError++;
			}
		}

		assertThat(onNext).isEqualTo(expectedOnNext);
		assertThat(onError).isEqualTo(expectedOnError);
	}

	@Test
	@SuppressWarnings("deprecation")
	void testHttp2ForMemoryLeaks() throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));

		disposableServer =
				HttpServer.create()
				          .port(0)
				          .protocol(HttpProtocol.H2)
				          .secure(spec -> spec.sslContext(serverCtx))
				          .handle((req, res) ->
				              res.sendString(Flux.range(0, 10)
				                                 .map(i -> "test")
				                                 .delayElements(Duration.ofMillis(4))))
				          .bindNow();


		HttpClient client =
				HttpClient.create()
				          .port(disposableServer.port())
				          .protocol(HttpProtocol.H2)
				          .secure(spec -> spec.sslContext(clientCtx));
		for (int i = 0; i < 1000; ++i) {
			try {
				client.get()
				      .uri("/")
				      .responseContent()
				      .aggregate()
				      .asString()
				      .timeout(Duration.ofMillis(ThreadLocalRandom.current().nextInt(1, 35)))
				      .block(Duration.ofMillis(100));
			}
			catch (Throwable t) {
				// ignore
			}
		}

		System.gc();
		for (int i = 0; i < 100000; ++i) {
			@SuppressWarnings("UnusedVariable")
			int[] arr = new int[100000];
		}
		System.gc();
	}

	@Test
	void testHttpClientDefaultSslProvider() {
		HttpClient client = HttpClient.create()
		                              .wiretap(true);

		doTestHttpClientDefaultSslProvider(client.protocol(HttpProtocol.H2));
		doTestHttpClientDefaultSslProvider(client.protocol(HttpProtocol.H2)
		                                         .secure());
		doTestHttpClientDefaultSslProvider(client.secure()
		                                         .protocol(HttpProtocol.H2));
		doTestHttpClientDefaultSslProvider(client.protocol(HttpProtocol.HTTP11)
		                                         .secure()
		                                         .protocol(HttpProtocol.H2));
	}

	private static void doTestHttpClientDefaultSslProvider(HttpClient client) {
		AtomicBoolean channel = new AtomicBoolean();
		StepVerifier.create(client.doOnRequest((req, conn) -> channel.set(conn.channel().parent() != null))
		                          .get()
		                          .uri("https://projectreactor.io/")
		                          .responseContent()
		                          .aggregate()
		                          .asString())
		            .expectNextMatches(s -> s.contains("Project Reactor"))
		            .expectComplete()
		            .verify(Duration.ofSeconds(30));

		assertThat(channel.get()).isTrue();
	}

	@Test
	void testIssue1394_SchemeHttpConfiguredH2CNegotiatedH2C() {
		// "prior-knowledge" is used and stream id is 3
		doTestIssue1394_SchemeHttp("3", HttpProtocol.H2C);
	}

	@Test
	void testIssue1394_SchemeHttpConfiguredH2CAndH2NegotiatedH2C() {
		// "prior-knowledge" is used and stream id is 3
		doTestIssue1394_SchemeHttp("3", HttpProtocol.H2, HttpProtocol.H2C);
	}

	@Test
	void testIssue1394_SchemeHttpConfiguredH2CAndHTTP11NegotiatedH2C() {
		// "Upgrade" header is used and stream id is 1
		doTestIssue1394_SchemeHttp("1", HttpProtocol.HTTP11, HttpProtocol.H2C);
	}

	@Test
	void testIssue1394_SchemeHttpConfiguredH2CAndHTTP11AndH2NegotiatedH2C() {
		// "Upgrade" header is used and stream id is 1
		doTestIssue1394_SchemeHttp("1", HttpProtocol.HTTP11, HttpProtocol.H2, HttpProtocol.H2C);
	}

	@Test
	void testIssue1394_SchemeHttpConfiguredHTTP11NegotiatedHTTP11() {
		// there is no header with stream id information
		doTestIssue1394_SchemeHttp("null", HttpProtocol.HTTP11);
	}

	@Test
	void testIssue1394_SchemeHttpConfiguredHTTP11AndH2NegotiatedHTTP11() {
		// there is no header with stream id information
		doTestIssue1394_SchemeHttp("null", HttpProtocol.HTTP11, HttpProtocol.H2);
	}

	@SuppressWarnings("deprecation")
	private void doTestIssue1394_SchemeHttp(String expectedStreamId, HttpProtocol... protocols) {
		disposableServer =
				createServer()
				          .host("localhost")
				          .protocol(HttpProtocol.HTTP11, HttpProtocol.H2C)
				          .handle((req, res) -> res.sendString(Mono.just("testIssue1394")))
				          .bindNow(Duration.ofSeconds(30));

		ProtocolSslContextSpec clientCtx;
		if (protocols.length == 1 && protocols[0] == HttpProtocol.HTTP11) {
			clientCtx = Http11SslContextSpec.forClient();
		}
		else {
			clientCtx = Http2SslContextSpec.forClient();
		}
		HttpClient.create()
		          .protocol(protocols)
		          .secure(spec -> spec.sslContext(clientCtx))
		          .wiretap(true)
		          .get()
		          .uri("http://localhost:" + disposableServer.port() + "/")
		          .responseSingle((res, bytes) -> Mono.just(res.responseHeaders().get("x-http2-stream-id", "null")))
		          .as(StepVerifier::create)
		          .expectNext(expectedStreamId)
		          .expectComplete()
		          .verify(Duration.ofSeconds(30));
	}

	@Test
	void testIssue1394_SchemeHttpsConfiguredH2NegotiatedH2() {
		doTestIssue1394_SchemeHttps(s -> !"null".equals(s), HttpProtocol.H2);
	}

	@Test
	void testIssue1394_SchemeHttpsConfiguredH2AndH2CNegotiatedH2() {
		doTestIssue1394_SchemeHttps(s -> !"null".equals(s), HttpProtocol.H2, HttpProtocol.H2C);
	}

	@Test
	void testIssue1394_SchemeHttpsConfiguredH2AndH2CAndHTTP11NegotiatedH2() {
		doTestIssue1394_SchemeHttps(s -> !"null".equals(s), HttpProtocol.HTTP11, HttpProtocol.H2, HttpProtocol.H2C);
	}

	@Test
	void testIssue1394_SchemeHttpsConfiguredH2AndHTTP11NegotiatedH2() {
		doTestIssue1394_SchemeHttps(s -> !"null".equals(s), HttpProtocol.HTTP11, HttpProtocol.H2);
	}

	@Test
	void testIssue1394_SchemeHttpsConfiguredHTTP11NegotiatedHTTP11() {
		doTestIssue1394_SchemeHttps("null"::equals, HttpProtocol.HTTP11);
	}

	@Test
	void testIssue1394_SchemeHttpsConfiguredHTTP11AndH2CNegotiatedHTTP11() {
		doTestIssue1394_SchemeHttps("null"::equals, HttpProtocol.HTTP11, HttpProtocol.H2C);
	}

	private static void doTestIssue1394_SchemeHttps(Predicate<String> predicate, HttpProtocol... protocols) {
		HttpClient.create()
		          .protocol(protocols)
		          .wiretap(true)
		          .get()
		          .uri("https://projectreactor.io")
		          .responseSingle((res, bytes) -> Mono.just(res.responseHeaders().get("x-http2-stream-id", "null")))
		          .as(StepVerifier::create)
		          .expectNextMatches(predicate)
		          .expectComplete()
		          .verify(Duration.ofSeconds(30));
	}

	@Test
	void testIssue1394_SchemeHttpConfiguredH2() {
		doTestIssue1394_ProtocolSchemeNotCompatible(HttpProtocol.H2, "http", H2_WITHOUT_TLS_CLIENT);
	}

	@Test
	void testIssue1394_SchemeHttpsConfiguredH2C() {
		doTestIssue1394_ProtocolSchemeNotCompatible(HttpProtocol.H2C, "https", H2C_WITH_TLS_CLIENT);
	}

	private static void doTestIssue1394_ProtocolSchemeNotCompatible(HttpProtocol protocol, String scheme, String expectedMessage) {
		HttpClient.create()
		          .protocol(protocol)
		          .wiretap(true)
		          .get()
		          .uri(scheme + "://projectreactor.io")
		          .responseSingle((res, bytes) -> Mono.just(res.responseHeaders().get("x-http2-stream-id")))
		          .as(StepVerifier::create)
		          .expectErrorMessage(expectedMessage)
		          .verify(Duration.ofSeconds(30));
	}

	/*
	 * https://github.com/reactor/reactor-netty/issues/1813
	 */
	@Test
	void testTooManyPermitsReturned_DefaultPool() throws Exception {
		testTooManyPermitsReturned(createClient(() -> disposableServer.address()));
	}

	/*
	 * https://github.com/reactor/reactor-netty/issues/1813
	 */
	@Test
	void testTooManyPermitsReturned_CustomPool() throws Exception {
		ConnectionProvider provider = ConnectionProvider.create("testTooManyPermitsReturned_CustomPool", 2);
		try {
			testTooManyPermitsReturned(createClient(provider, () -> disposableServer.address()));
		}
		finally {
			provider.disposeLater()
			        .block(Duration.ofSeconds(5));
		}
	}

	@SuppressWarnings("deprecation")
	private void testTooManyPermitsReturned(HttpClient client) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));

		disposableServer =
				createServer()
				        .protocol(HttpProtocol.H2)
				        .secure(sslContextSpec -> sslContextSpec.sslContext(serverCtx))
				        .handle((req, res) -> res.sendString(Mono.just("testTooManyPermitsReturned")))
				        .bindNow();

		HttpClient newClient =
				client.secure(sslContextSpec -> sslContextSpec.sslContext(clientCtx))
				      .protocol(HttpProtocol.H2);

		IntStream.range(0, 10)
		         .forEach(index ->
		             newClient.get()
		                      .uri("/")
		                      .responseContent()
		                      .aggregate()
		                      .asString()
		                      .as(StepVerifier::create)
		                      .expectNext("testTooManyPermitsReturned")
		                      .expectComplete()
		                      .verify(Duration.ofSeconds(30)));
	}

	@Test
	void testIssue1789() throws Exception {
		doTestMaxActiveStreams(HttpClient.create(), 1, 1, 1, 2, 0);
	}

	@Test
	void testPR2659_SchemeHttpConfiguredNoSsl() {
		doTestPR2659_SchemeHttp("1");
	}

	private void doTestPR2659_SchemeHttp(String expectedStreamId) {
		disposableServer =
				createServer()
				        .host("localhost")
				        .protocol(HttpProtocol.HTTP11, HttpProtocol.H2C)
				        .handle((req, res) -> res.sendString(Mono.just("testPR2659")))
				        .bindNow(Duration.ofSeconds(30));

		HttpClient.create()
		          .protocol(HttpProtocol.HTTP11, HttpProtocol.H2, HttpProtocol.H2C)
		          .wiretap(true)
		          .get()
		          .uri("http://localhost:" + disposableServer.port() + "/")
		          .responseSingle((res, bytes) -> Mono.just(res.responseHeaders().get("x-http2-stream-id", "null")))
		          .as(StepVerifier::create)
		          .expectNext(expectedStreamId)
		          .expectComplete()
		          .verify(Duration.ofSeconds(30));
	}

	@Test
	void testPR2659_SchemeHttpsConfiguredWithSsl() {
		doTestPR2659_SchemeHttps(s -> !"null".equals(s));
	}

	@SuppressWarnings("deprecation")
	private static void doTestPR2659_SchemeHttps(Predicate<String> predicate) {
		HttpClient.create()
		          .protocol(HttpProtocol.HTTP11, HttpProtocol.H2, HttpProtocol.H2C)
		          .secure(sslContextSpec -> sslContextSpec.sslContext(Http2SslContextSpec.forClient()))
		          .wiretap(true)
		          .get()
		          .uri("https://projectreactor.io")
		          .responseSingle((res, bytes) -> Mono.just(res.responseHeaders().get("x-http2-stream-id", "null")))
		          .as(StepVerifier::create)
		          .expectNextMatches(predicate)
		          .expectComplete()
		          .verify(Duration.ofSeconds(30));
	}

	@ParameterizedTest
	@MethodSource("h2cCompatibleCombinations")
	void testMaxStreamsH2C(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) {
		ConnectionProvider provider = ConnectionProvider.create("testMaxStreamsH2C", 1);
		try {
			doTestMaxStreams(createServer().protocol(serverProtocols),
					createClient(provider, () -> disposableServer.address()).protocol(clientProtocols));
		}
		finally {
			provider.disposeLater().block(Duration.ofSeconds(5));
		}
	}

	@ParameterizedTest
	@MethodSource("h2CompatibleCombinations")
	@SuppressWarnings("deprecation")
	void testMaxStreamsH2(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
		ConnectionProvider provider = ConnectionProvider.create("testMaxStreamsH2", 1);
		try {
			doTestMaxStreams(createServer().protocol(serverProtocols).secure(spec -> spec.sslContext(serverCtx)),
					createClient(provider, () -> disposableServer.address()).protocol(clientProtocols).secure(spec -> spec.sslContext(clientCtx)));
		}
		finally {
			provider.disposeLater().block(Duration.ofSeconds(5));
		}
	}

	private void doTestMaxStreams(HttpServer server, HttpClient client) {
		Sinks.One<String> goAwaySent = Sinks.one();
		disposableServer =
				server.childObserve((conn, state) -> {
				          if (state == CONFIGURED) {
				              Http2FrameCodec http2FrameCodec = conn.channel().parent().pipeline().get(Http2FrameCodec.class);
				              Http2Connection.Listener goAwayFrameListener = Mockito.mock(Http2Connection.Listener.class);
				              Mockito.doAnswer(invocation -> {
				                         goAwaySent.tryEmitValue("goAwaySent");
				                         return null;
				                     })
				                     .when(goAwayFrameListener)
				                     .onGoAwaySent(Mockito.anyInt(), Mockito.anyLong(), Mockito.any());
				              http2FrameCodec.connection().addListener(goAwayFrameListener);
				          }
				      })
				      .http2Settings(spec -> spec.maxStreams(2))
				      .handle((req, res) -> res.sendString(Mono.just("doTestMaxStreams")))
				      .bindNow();

		Flux.range(0, 2)
		    .flatMap(i ->
		        client.get()
		              .uri("/")
		              .responseSingle((res, bytes) -> bytes.asString()))
		    .collectList()
		    .zipWith(goAwaySent.asMono())
		    .as(StepVerifier::create)
		    .assertNext(t -> assertThat(t.getT1()).isNotNull().hasSize(2).allMatch("doTestMaxStreams"::equals))
		    .expectComplete()
		    .verify(Duration.ofSeconds(10));
	}

	@ParameterizedTest
	@MethodSource("h2cCompatibleCombinations")
	void testEmptyDataFrameH2C(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) {
		doTestEmptyDataFrame(createServer().protocol(serverProtocols),
				createClient(() -> disposableServer.address()).protocol(clientProtocols));
	}

	@ParameterizedTest
	@MethodSource("h2CompatibleCombinations")
	@SuppressWarnings("deprecation")
	void testEmptyDataFrameH2(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));

		doTestEmptyDataFrame(createServer().protocol(serverProtocols).secure(spec -> spec.sslContext(serverCtx)),
				createClient(() -> disposableServer.address()).protocol(clientProtocols).secure(spec -> spec.sslContext(clientCtx)));
	}

	private void doTestEmptyDataFrame(HttpServer server, HttpClient client) {
		disposableServer =
				// Intentionality sends Flux with empty strings as we want to have
				// OUTBOUND HEADERS(endStream=false) followed by OUTBOUND DATA(endStream=true length=0)
				server.handle((req, res) -> res.sendString(Flux.just("", "")))
				      .bindNow();

		String expectation = "EMPTY";
		client.get()
		      .uri("/")
		      .response((res, bytes) -> bytes.defaultIfEmpty(Unpooled.wrappedBuffer(expectation.getBytes(Charset.defaultCharset()))))
		      .as(StepVerifier::create)
		      .expectNextMatches(buf -> expectation.equals(buf.toString(Charset.defaultCharset())))
		      .expectComplete()
		      .verify(Duration.ofSeconds(10));
	}

	@ParameterizedTest
	@MethodSource("h2cCompatibleCombinations")
	void h2cClientSendsError(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) {
		ConnectionProvider provider = ConnectionProvider.create("h2cClientSendsError", 1);
		try {
			http2ClientSendsError(createServer().protocol(serverProtocols),
					createClient(provider, () -> disposableServer.address()).protocol(clientProtocols));
		}
		finally {
			provider.disposeLater()
			        .block(Duration.ofSeconds(5));
		}
	}

	@ParameterizedTest
	@MethodSource("h2CompatibleCombinations")
	@SuppressWarnings("deprecation")
	void h2ClientSendsError(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
		ConnectionProvider provider = ConnectionProvider.create("h2ClientSendsError", 1);
		try {
			http2ClientSendsError(createServer().protocol(serverProtocols).secure(spec -> spec.sslContext(serverCtx)),
					createClient(provider, () -> disposableServer.address()).protocol(clientProtocols).secure(spec -> spec.sslContext(clientCtx)));
		}
		finally {
			provider.disposeLater()
			        .block(Duration.ofSeconds(5));
		}
	}

	@ParameterizedTest
	@MethodSource("h2CompatibleCombinations")
	@SuppressWarnings("deprecation")
	void testTrailerHeadersPseudoHeaderNotAllowedH2(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
		testTrailerHeadersPseudoHeaderNotAllowed(
				createServer().protocol(serverProtocols).secure(spec -> spec.sslContext(serverCtx)),
				createClient(() -> disposableServer.address()).protocol(clientProtocols).secure(spec -> spec.sslContext(clientCtx)));
	}

	@ParameterizedTest
	@MethodSource("h2cCompatibleCombinations")
	void testTrailerHeadersPseudoHeaderNotAllowedH2C(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) {
		testTrailerHeadersPseudoHeaderNotAllowed(
				createServer().protocol(serverProtocols),
				createClient(() -> disposableServer.address()).protocol(clientProtocols));
	}

	private void testTrailerHeadersPseudoHeaderNotAllowed(HttpServer server, HttpClient client) {
		disposableServer =
				server.handle((req, res) ->
				          res.header(HttpHeaderNames.TRAILER, ":protocol")
				             .trailerHeaders(h -> h.set(":protocol", "test"))
				             .sendString(Flux.just("testTrailerHeaders", "PseudoHeaderNotAllowed")))
				      .bindNow();

		// Trailers MUST NOT include pseudo-header fields
		client.get()
		      .uri("/")
		      .responseSingle((res, bytes) -> bytes.asString().defaultIfEmpty("empty").zipWith(res.trailerHeaders()))
		      .as(StepVerifier::create)
		      .expectNextMatches(t -> "testTrailerHeadersPseudoHeaderNotAllowed".equals(t.getT1()) &&
		              "empty".equals(t.getT2().get(":protocol", "empty")))
		      .expectComplete()
		      .verify(Duration.ofSeconds(5));
	}

	private void http2ClientSendsError(HttpServer server, HttpClient client) {
		disposableServer =
				server.http2Settings(spec -> spec.maxConcurrentStreams(1))
				      .handle((req, res) -> Mono.empty())
				      .bindNow();

		Mono<String> content =
				client.post()
				      .uri("/")
				      .send(Mono.error(new RuntimeException("http2ClientSendsError")))
				      .responseContent()
				      .aggregate()
				      .asString();

		List<Signal<String>> result =
				Flux.range(1, 3)
				    .flatMapDelayError(i -> content, 256, 32)
				    .materialize()
				    .collectList()
				    .block(Duration.ofSeconds(10));

		assertThat(result)
				.isNotNull()
				.hasSize(1)
				.allMatch(Signal::hasError);
		Throwable error = result.get(0).getThrowable();
		assertThat(error).isNotNull();
		assertThat(error.getSuppressed())
				.isNotNull()
				.hasSize(3)
				.allMatch(throwable -> "http2ClientSendsError".equals(throwable.getMessage()));
	}

	@ParameterizedTest
	@MethodSource("h2CompatibleCombinations")
	@SuppressWarnings("deprecation")
	void testMaxRstFramesPerWindowDefaultH2(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
		doTestMaxRstFramesPerWindow(createServer().protocol(serverProtocols).secure(spec -> spec.sslContext(serverCtx)),
				createClient(() -> disposableServer.address()).protocol(clientProtocols).secure(spec -> spec.sslContext(clientCtx)),
				spec -> {},
				new String[]{"server: decoder=200:30 encoder=200:30", "client: "});
	}

	@ParameterizedTest
	@MethodSource("h2CompatibleCombinations")
	@SuppressWarnings("deprecation")
	void testMaxRstFramesPerWindowH2(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
						.configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
		// Not the wildcard address, on macOS with JDK 8 closing such a connection may block the event loop for one second
		doTestMaxRstFramesPerWindow(createServer().host("localhost").protocol(serverProtocols).secure(spec -> spec.sslContext(serverCtx)),
				createClient(() -> disposableServer.address()).protocol(clientProtocols).secure(spec -> spec.sslContext(clientCtx)),
				spec -> spec.maxDecodedRstFramesPerWindow(30, 10).maxEncodedRstFramesPerWindow(40, 20),
				new String[]{"server: decoder=30:10 encoder=40:20", "client: decoder=30:10 encoder=40:20"});
	}

	@ParameterizedTest
	@MethodSource("h2cCompatibleCombinations")
	void testMaxRstFramesPerWindowDefaultH2C(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) {
		doTestMaxRstFramesPerWindow(createServer().protocol(serverProtocols),
				createClient(() -> disposableServer.address()).protocol(clientProtocols),
				spec -> {},
				new String[]{"server: decoder=200:30 encoder=200:30", "client: "});
	}

	@ParameterizedTest
	@MethodSource("h2cCompatibleCombinations")
	void testMaxRstFramesPerWindowH2C(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) {
		doTestMaxRstFramesPerWindow(createServer().protocol(serverProtocols),
				createClient(() -> disposableServer.address()).protocol(clientProtocols),
				spec -> spec.maxDecodedRstFramesPerWindow(30, 10).maxEncodedRstFramesPerWindow(40, 20),
				new String[]{"server: decoder=30:10 encoder=40:20", "client: decoder=30:10 encoder=40:20"});
	}

	private void doTestMaxRstFramesPerWindow(HttpServer server, HttpClient client, Consumer<Http2SettingsSpec.Builder> spec,
			String[] expectations) {
		disposableServer =
				server.http2Settings(spec)
				      .handle((req, res) -> {
				          AtomicReference<Http2FrameCodec> serverCodec = new AtomicReference<>();
				          return res.withConnection(conn -> serverCodec.set(conn.channel().parent().pipeline().get(Http2FrameCodec.class)))
				                    .sendString(Mono.just("server: " + getValuesReflection(serverCodec.get())));
				      })
				      .bindNow();

		AtomicReference<Http2FrameCodec> clientCodec = new AtomicReference<>();
		client.http2Settings(spec)
		      .doOnResponse((res, conn) -> clientCodec.set(conn.channel().parent().pipeline().get(Http2FrameCodec.class)))
		      .get()
		      .uri("/")
		      .responseSingle((res, bytes) -> bytes.asString().zipWith(Mono.just("client: " + getValuesReflection(clientCodec.get()))))
		      .as(StepVerifier::create)
		      .expectNextMatches(t -> expectations[0].equals(t.getT1()) && expectations[1].equals(t.getT2()))
		      .expectComplete()
		      .verify(Duration.ofSeconds(5));
	}

	@ParameterizedTest
	@MethodSource("h2cCompatibleCombinations")
	void testMaxConnectionsLimitH2C(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		doTestMaxConnectionsLimit(server -> server.protocol(serverProtocols), client -> client.protocol(clientProtocols));
	}

	@ParameterizedTest
	@MethodSource("h2CompatibleCombinations")
	void testMaxConnectionsLimitH2(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
		doTestMaxConnectionsLimit(
				server -> server.protocol(serverProtocols)
				                .secure(spec -> spec.sslContext((SslProvider.GenericSslContextSpec<?>) serverCtx)),
				client -> client.protocol(clientProtocols)
				                .secure(spec -> spec.sslContext((SslProvider.GenericSslContextSpec<?>) clientCtx)));
	}

	void doTestMaxConnectionsLimit(Function<HttpServer, HttpServer> serverCustomizer, Function<HttpClient, HttpClient> clientCustomizer) throws Exception {
		List<Connection> connections = new ArrayList<>(3);
		try {
			AtomicInteger connectionCount = new AtomicInteger();

			disposableServer =
					serverCustomizer.apply(
					        createServer()
					                .maxConnections(2)
					                .doOnConnection(connection -> connectionCount.incrementAndGet())
					                .handle((req, res) -> res.sendString(Mono.just("OK"))))
					        .bindNow();

			CountDownLatch latch = new CountDownLatch(3);
			AtomicInteger successCount = new AtomicInteger();
			AtomicInteger failureCount = new AtomicInteger();

			for (int i = 0; i < 3; i++) {
				clientCustomizer.apply(
				        HttpClient.newConnection()
				                  .remoteAddress(() -> disposableServer.address())
				                  .wiretap(true)
				                  .doOnRequest((req, conn) -> connections.add(conn)))
				        .get()
				        .uri("/")
				        .responseContent()
				        .aggregate()
				        .asString()
				        .subscribe(
				            s -> {
				                successCount.incrementAndGet();
				                latch.countDown();
				            },
				            e -> {
				                failureCount.incrementAndGet();
				                latch.countDown();
				            });
			}

			assertThat(latch.await(10, TimeUnit.SECONDS)).isTrue();
			assertThat(connectionCount.get()).isEqualTo(2);
			assertThat(successCount.get()).isEqualTo(2);
			assertThat(failureCount.get()).isEqualTo(1);
		}
		finally {
			for (Connection conn : connections) {
				conn.dispose();
			}
		}
	}

	static String getValuesReflection(Http2FrameCodec obj) {
		if (obj == null) {
			return "null";
		}
		String result = "";
		try {
			Object decoderObj = obj.decoder();
			Field field1 = decoderObj.getClass().getDeclaredField("maxRstFramesPerWindow");
			field1.setAccessible(true);
			Integer maxRstFramesPerWindow = (Integer) field1.get(decoderObj);
			Field field2 = decoderObj.getClass().getDeclaredField("secondsPerWindow");
			field2.setAccessible(true);
			Integer secondsPerWindow = (Integer) field2.get(decoderObj);
			result = "decoder=" + maxRstFramesPerWindow + ":" + secondsPerWindow;
		}
		catch (NoSuchFieldException | IllegalAccessException e) {
			// no-op
		}
		try {
			Object encoderObj = obj.encoder();
			Field field3 = encoderObj.getClass().getDeclaredField("maxRstFramesPerWindow");
			field3.setAccessible(true);
			Integer maxRstFramesPerWindow = (Integer) field3.get(encoderObj);
			Field field4 = encoderObj.getClass().getDeclaredField("nanosPerWindow");
			field4.setAccessible(true);
			Long nanosPerWindow = (Long) field4.get(encoderObj);
			result += " encoder=" + maxRstFramesPerWindow + ":" + nanosPerWindow / 1000000000;
		}
		catch (NoSuchFieldException | IllegalAccessException e) {
			//no-op
		}
		return result;
	}

	@ParameterizedTest
	@MethodSource("h2CompatibleCombinations")
	@SuppressWarnings("deprecation")
	void testFlushConsolidationHandlerH2(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
		doTestForSpecificHandler(createServer().protocol(serverProtocols).secure(spec -> spec.sslContext(serverCtx)),
				createClient(() -> disposableServer.address()).protocol(clientProtocols).secure(spec -> spec.sslContext(clientCtx)),
				NettyPipeline.H2Flush);
	}

	@ParameterizedTest
	@MethodSource("h2cCompatibleCombinations")
	void testFlushConsolidationHandlerH2C(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) {
		doTestForSpecificHandler(createServer().protocol(serverProtocols),
				createClient(() -> disposableServer.address()).protocol(clientProtocols),
				NettyPipeline.H2Flush);
	}

	@ParameterizedTest
	@MethodSource("h2CompatibleCombinations")
	@SuppressWarnings("deprecation")
	void testH2MaxStreamsHandlerH2(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
		doTestForSpecificHandler(createServer().protocol(serverProtocols).secure(spec -> spec.sslContext(serverCtx)),
				createClient(() -> disposableServer.address()).protocol(clientProtocols).secure(spec -> spec.sslContext(clientCtx)),
				NettyPipeline.H2MaxStreamsHandler);
	}

	@ParameterizedTest
	@MethodSource("h2cCompatibleCombinations")
	void testH2MaxStreamsHandlerH2C(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) {
		doTestForSpecificHandler(createServer().protocol(serverProtocols),
				createClient(() -> disposableServer.address()).protocol(clientProtocols),
				NettyPipeline.H2MaxStreamsHandler);
	}

	private void doTestForSpecificHandler(HttpServer server, HttpClient client, String handlerName) {
		disposableServer =
				server.handle((req, res) -> res.sendString(Mono.just("doTestForSpecificHandler")))
				      .bindNow();

		AtomicBoolean handlerExists = new AtomicBoolean(false);
		client.doOnResponse((res, conn) -> handlerExists.set(conn.channel().parent().pipeline().get(handlerName) != null))
		      .get()
		      .uri("/")
		      .responseContent()
		      .aggregate()
		      .asString()
		      .as(StepVerifier::create)
		      .expectNext("doTestForSpecificHandler")
		      .expectComplete()
		      .verify(Duration.ofSeconds(5));

		assertThat(handlerExists.get()).isTrue();
	}

	@ParameterizedTest
	@MethodSource("h2CompatibleCombinations")
	@SuppressWarnings("deprecation")
	void testMaxConcurrentStreamsDynamicUpdateH2(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
		doTestMaxConcurrentStreamsDynamicUpdate(
				server -> server.protocol(serverProtocols).secure(spec -> spec.sslContext(serverCtx)),
				client -> client.protocol(clientProtocols).secure(spec -> spec.sslContext(clientCtx)));
	}

	@ParameterizedTest
	@MethodSource("h2cCompatibleCombinations")
	void testMaxConcurrentStreamsDynamicUpdateH2C(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		doTestMaxConcurrentStreamsDynamicUpdate(
				server -> server.protocol(serverProtocols),
				client -> client.protocol(clientProtocols));
	}

	@ParameterizedTest
	@MethodSource("h2CompatibleCombinations")
	@SuppressWarnings("deprecation")
	void testMaxConcurrentStreamsSupplierH2(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) throws Exception {
		Http2SslContextSpec serverCtx = Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
		Http2SslContextSpec clientCtx =
				Http2SslContextSpec.forClient()
				                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
		doTestMaxConcurrentStreamsSupplier(
				server -> server.protocol(serverProtocols).secure(spec -> spec.sslContext(serverCtx)),
				client -> client.protocol(clientProtocols).secure(spec -> spec.sslContext(clientCtx)));
	}

	@ParameterizedTest
	@MethodSource("h2cCompatibleCombinations")
	void testMaxConcurrentStreamsSupplierH2C(HttpProtocol[] serverProtocols, HttpProtocol[] clientProtocols) {
		doTestMaxConcurrentStreamsSupplier(
				server -> server.protocol(serverProtocols),
				client -> client.protocol(clientProtocols));
	}

	private void doTestMaxConcurrentStreamsSupplier(
			Function<HttpServer, HttpServer> serverCustomizer,
			Function<HttpClient, HttpClient> clientCustomizer) {
		AtomicLong maxConcurrentStreams = new AtomicLong();
		disposableServer =
				serverCustomizer.apply(
				        createServer()
				                .http2Settings(settings -> settings.maxConcurrentStreamsSupplier(maxConcurrentStreams::incrementAndGet))
				                .handle((req, res) -> res.sendString(Mono.just("testMaxConcurrentStreamsSupplier"))))
				        .bindNow();

		assertThat(maxConcurrentStreams).hasValue(0);
		ConnectionProvider provider = ConnectionProvider.create("testMaxConcurrentStreamsSupplier", 1);
		try {
			AtomicReference<Channel> parentChannel = new AtomicReference<>();
			HttpClient client = clientCustomizer.apply(createClient(provider, () -> disposableServer.address()))
			        .doOnResponse((res, conn) -> {
			            Channel channel = conn.channel().parent();
			            if (!parentChannel.compareAndSet(null, channel)) {
			                assertThat(channel).isSameAs(parentChannel.get());
			            }
			        });

			checkMaxConcurrentStreams(client, 1);
			assertThat(maxConcurrentStreams).hasValue(1);

			checkMaxConcurrentStreams(clientCustomizer.apply(createClientNewConnection(disposableServer.port())), 2);
			assertThat(maxConcurrentStreams).hasValue(2);

			checkMaxConcurrentStreams(client, 1);
			assertThat(maxConcurrentStreams).hasValue(2);
		}
		finally {
			provider.disposeLater().block(Duration.ofSeconds(5));
		}
	}

	private void checkMaxConcurrentStreams(HttpClient client, int expected) {
		client.doOnResponse((res, conn) -> {
			        Http2FrameCodec codec = conn.channel().parent().pipeline().get(Http2FrameCodec.class);
			        assertThat(codec).isNotNull();
			        assertThat(codec.connection().local().maxActiveStreams()).isEqualTo(expected);
		        })
		      .get()
		      .uri("/")
		      .responseContent()
		      .aggregate()
		      .asString()
		      .as(StepVerifier::create)
		      .expectNext("testMaxConcurrentStreamsSupplier")
		      .expectComplete()
		      .verify(Duration.ofSeconds(30));
	}

	@SuppressWarnings("FutureReturnValueIgnored")
	private void doTestMaxConcurrentStreamsDynamicUpdate(
			Function<HttpServer, HttpServer> serverCustomizer,
			Function<HttpClient, HttpClient> clientCustomizer) throws Exception {
		AtomicReference<Channel> serverParentChannel = new AtomicReference<>();
		disposableServer =
				serverCustomizer.apply(
				        createServer()
				                .http2Settings(setting -> setting.maxConcurrentStreams(100))
				                .handle((req, res) ->
				                    res.withConnection(conn -> {
				                        Channel parentChannel = conn.channel().parent();
				                        if (serverParentChannel.compareAndSet(null, parentChannel)) {
				                            Http2Settings settings = new Http2Settings().maxConcurrentStreams(1);
				                            //"FutureReturnValueIgnored" this is deliberate
				                            parentChannel.writeAndFlush(new DefaultHttp2SettingsFrame(settings));
				                        }
				                    })
				                    .sendString(Mono.just("testMaxConcurrentStreamsDynamicUpdate")
				                                    .delayElement(Duration.ofMillis(500)))))
				        .bindNow();

		ConnectionProvider provider =
				ConnectionProvider.builder("testMaxConcurrentStreamsDynamicUpdate")
				                  .maxConnections(1)
				                  .pendingAcquireTimeout(Duration.ofMillis(50))
				                  .build();
		try {
			CountDownLatch settingsReceivedLatch = new CountDownLatch(1);
			HttpClient client =
					clientCustomizer.apply(
					        createClient(provider, () -> disposableServer.address())
					                .doOnChannelInit((obs, ch, addr) -> ch.pipeline().addLast(
					                    "testMaxConcurrentStreamsDynamicUpdate",
					                    new ChannelInboundHandlerAdapter() {
					                        @Override
					                        public void channelRead(ChannelHandlerContext ctx, Object msg) {
					                            if (msg instanceof Http2SettingsFrame) {
					                                settingsReceivedLatch.countDown();
					                            }
					                            ctx.fireChannelRead(msg);
					                        }
					                    })));

			client.get()
			      .uri("/")
			      .responseContent()
			      .aggregate()
			      .asString()
			      .as(StepVerifier::create)
			      .expectNext("testMaxConcurrentStreamsDynamicUpdate")
			      .expectComplete()
			      .verify(Duration.ofSeconds(30));

			assertThat(settingsReceivedLatch.await(5, TimeUnit.SECONDS)).isTrue();

			List<? extends Signal<? extends String>> results =
					Flux.range(0, 2)
					    .flatMapDelayError(i ->
					            client.get()
					                  .uri("/")
					                  .responseContent()
					                  .aggregate()
					                  .asString()
					                  .materialize(),
					            256, 32)
					    .collectList()
					    .block(Duration.ofSeconds(30));

			assertThat(results).isNotNull().hasSize(2);

			long successCount = results.stream().filter(s -> s.isOnNext()).count();
			long errorCount = results.stream()
			        .filter(s -> s.isOnError())
			        .filter(s -> s.getThrowable() instanceof PoolAcquireTimeoutException)
			        .count();

			assertThat(successCount).isEqualTo(1);
			assertThat(errorCount).isEqualTo(1);
		}
		finally {
			provider.disposeLater()
			        .block(Duration.ofSeconds(5));
		}
	}
}
