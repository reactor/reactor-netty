/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.quic.echo;

import io.netty.handler.codec.quic.QuicSslContext;
import io.netty.handler.codec.quic.QuicSslContextBuilder;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import reactor.core.publisher.Mono;
import reactor.netty.quic.QuicClient;
import reactor.netty.quic.QuicConnection;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;

/**
 * A QUIC client that sends a package to the QUIC server and
 * receives the same content that was sent.
 *
 * @author Violeta Georgieva
 */
public class EchoClient {
	static final int PORT = Integer.parseInt(System.getProperty("port", "8443"));
	static final boolean WIRETAP = System.getProperty("wiretap") != null;

	public static void main(String[] args) throws Exception {
		QuicSslContext clientCtx =
				QuicSslContextBuilder.forClient()
				                     .trustManager(InsecureTrustManagerFactory.INSTANCE)
				                     .applicationProtocols("http/1.1")
				                     .build();

		CountDownLatch latch = new CountDownLatch(1);
		QuicConnection connection =
				QuicClient.create()
				          .bindAddress(() -> new InetSocketAddress(0))
				          .remoteAddress(() -> new InetSocketAddress("127.0.0.1", PORT))
				          .secure(clientCtx)
				          .wiretap(WIRETAP)
				          .idleTimeout(Duration.ofSeconds(5))
				          .initialSettings(spec ->
				              spec.maxData(10000000)
				                  .maxStreamDataBidirectionalLocal(1000000))
				          .connectNow();

		connection.createStream((in, out) -> out.sendString(Mono.just("echo"))
		                                        .then(in.receive()
		                                                .asString()
		                                                .doOnNext(s -> {
		                                                    System.out.println("Received " + s);
		                                                    latch.countDown();
		                                                })
		                                                .then()))
		          .subscribe();

		latch.await();
	}
}
