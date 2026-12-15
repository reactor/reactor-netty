/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.quic.client.stream;

// tag::snippet-application[]
import io.netty.handler.codec.quic.QuicSslContext;
import io.netty.handler.codec.quic.QuicSslContextBuilder;
import reactor.core.publisher.Mono;
import reactor.netty.quic.QuicClient;
import reactor.netty.quic.QuicConnection;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;

public class Application {

	public static void main(String[] args) throws InterruptedException {
		QuicSslContext clientCtx =
				QuicSslContextBuilder.forClient()
				                     .applicationProtocols("http/1.1")
				                     .build();

		QuicConnection connection =
				QuicClient.create()
				          .bindAddress(() -> new InetSocketAddress(0))
				          .remoteAddress(() -> new InetSocketAddress("127.0.0.1", 8080))
				          .secure(clientCtx)
				          .idleTimeout(Duration.ofSeconds(5))
				          .initialSettings(spec ->
				              spec.maxData(10000000)
				                  .maxStreamDataBidirectionalLocal(1000000))
				          .connectNow();

		CountDownLatch latch = new CountDownLatch(1);
		connection.createStream((in, out) ->             //<1>
		              out.sendString(Mono.just("Hello")) //<2>
		                 .then(in.receive()              //<3>
		                         .asString()
		                         .doOnNext(s -> {
		                             System.out.println("CLIENT RECEIVED: " + s);
		                             latch.countDown();
		                         })
		                         .then()))
		          .subscribe();

		latch.await();

		connection.onDispose()
		          .block();
	}
}
// end::snippet-application[]