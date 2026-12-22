/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import io.netty.channel.Channel;
import io.netty.handler.codec.quic.InsecureQuicTokenHandler;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import io.netty.pkitesting.CertificateBuilder;
import io.netty.pkitesting.X509Bundle;
import io.netty.util.AttributeKey;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.netty.ConnectionObserver;
import reactor.netty.DisposableServer;
import reactor.netty.http.Http3SslContextSpec;
import reactor.netty.http.HttpProtocol;
import reactor.netty.http.server.HttpServer;
import reactor.netty.resources.ConnectionProvider;
import reactor.test.StepVerifier;
import reactor.util.context.Context;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static reactor.netty.ReactorNetty.getChannelContext;

/**
 * This test class verifies {@link Http3ConnectionProvider}.
 *
 * @author Violeta Georgieva
 */
class Http3ConnectionProviderTest {

	static X509Bundle ssc;

	@Nullable DisposableServer disposableServer;

	@BeforeAll
	static void createSelfSignedCertificate() throws Exception {
		ssc = new CertificateBuilder().subject("CN=localhost").setIsCertificateAuthority(true).buildSelfSigned();
	}

	@AfterEach
	void disposeServer() {
		if (disposableServer != null) {
			disposableServer.disposeNow();
		}
	}

	@Test
	void testHttp3ConnectionDoesNotRetainCompletedRequests() throws Exception {
		Http3SslContextSpec serverCtx = Http3SslContextSpec.forServer(ssc.toTempPrivateKeyPem(), null, ssc.toTempCertChainPem());
		disposableServer =
				HttpServer.create()
				          .port(0)
				          .wiretap(true)
				          .protocol(HttpProtocol.HTTP3)
				          .secure(spec -> spec.sslContext(serverCtx))
				          .http3Settings(spec -> spec.idleTimeout(Duration.ofSeconds(5))
				                                     .maxData(10000000)
				                                     .maxStreamDataBidirectionalLocal(1000000)
				                                     .maxStreamDataBidirectionalRemote(1000000)
				                                     .maxStreamsBidirectional(100)
				                                     .tokenHandler(InsecureQuicTokenHandler.INSTANCE))
				          .handle((req, res) -> res.sendString(Mono.just("testHttp3ConnectionDoesNotRetainCompletedRequests")))
				          .bindNow();

		ConnectionProvider provider = ConnectionProvider.create("testHttp3ConnectionDoesNotRetainCompletedRequests", 1);
		try {
			Http3SslContextSpec clientCtx =
					Http3SslContextSpec.forClient()
					                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
			HttpClient client =
					HttpClient.create(provider)
					          .port(disposableServer.port())
					          .wiretap(true)
					          .protocol(HttpProtocol.HTTP3)
					          .secure(spec -> spec.sslContext(clientCtx))
					          .http3Settings(spec -> spec.idleTimeout(Duration.ofSeconds(5))
					                                     .maxData(10000000)
					                                     .maxStreamDataBidirectionalLocal(1000000));

			AtomicReference<@Nullable Channel> connection = new AtomicReference<>();
			// The first request opens the connection, the second one reuses it
			for (int i = 0; i < 2; i++) {
				CountDownLatch streamClosed = new CountDownLatch(1);
				client.doOnResponse((res, conn) -> {
				          connection.set(conn.channel().parent());
				          conn.channel().closeFuture().addListener(f -> streamClosed.countDown());
				      })
				      .get()
				      .uri("/")
				      .responseContent()
				      .aggregate()
				      .asString()
				      .contextWrite(Context.of("requestId", i))
				      .as(StepVerifier::create)
				      .expectNext("testHttp3ConnectionDoesNotRetainCompletedRequests")
				      .expectComplete()
				      .verify(Duration.ofSeconds(5));

				assertThat(streamClosed.await(5, TimeUnit.SECONDS)).isTrue();

				Channel channel = connection.get();
				assertThat(channel).isNotNull();

				// The connection is not owned by a request
				assertThat(channel.attr(Http3ConnectionProvider.OWNER).get())
						.isInstanceOf(Http2ConnectionProvider.SlotOwner.class);

				// The connection does not keep the request that opened it
				Http3ConnectionProvider.PooledConnectionAllocator.Http3MaxStreamsHandler maxStreamsHandler =
						channel.pipeline().get(Http3ConnectionProvider.PooledConnectionAllocator.Http3MaxStreamsHandler.class);
				assertThat(maxStreamsHandler).isNotNull();
				assertThat(maxStreamsHandler.sink).isNull();

				Channel parent = channel.parent();
				assertThat(parent).isNotNull();
				assertThat(getChannelContext(parent)).isNull();
				ConnectionObserver parentOwner = parent.attr(AttributeKey.<ConnectionObserver>valueOf("connectionOwner")).get();
				assertThat(parentOwner).isNotNull();
				assertThat(parentOwner.currentContext().hasKey("requestId")).isFalse();
			}
		}
		finally {
			provider.disposeLater()
			        .block(Duration.ofSeconds(5));
		}
	}
}
