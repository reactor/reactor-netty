/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.http.echo;

import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import reactor.core.publisher.Mono;
import reactor.netty.ByteBufFlux;
import reactor.netty.http.Http11SslContextSpec;
import reactor.netty.http.Http2SslContextSpec;
import reactor.netty.http.Http3SslContextSpec;
import reactor.netty.http.HttpProtocol;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

/**
 * An HTTP client that sends POST request to the HTTP server and
 * receives as a response the content that was sent as a request.
 *
 * @author Violeta Georgieva
 */
public final class EchoClient {

	static final boolean SECURE = System.getProperty("secure") != null;
	static final int PORT = Integer.parseInt(System.getProperty("port", SECURE ? "8443" : "8080"));
	static final boolean WIRETAP = System.getProperty("wiretap") != null;
	static final boolean COMPRESS = System.getProperty("compress") != null;
	static final boolean HTTP2 = System.getProperty("http2") != null;
	static final boolean HTTP3 = System.getProperty("http3") != null;

	public static void main(String[] args) {
		HttpClient client =
				HttpClient.create()
				          .port(PORT)
				          .wiretap(WIRETAP)
				          .compress(COMPRESS);

		if (SECURE) {
			if (HTTP2) {
				Http2SslContextSpec http2SslContextSpec =
						Http2SslContextSpec.forClient()
						                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
				client = client.secure(spec -> spec.sslContext(http2SslContextSpec));
			}
			else if (HTTP3) {
				Http3SslContextSpec http3SslContextSpec =
						Http3SslContextSpec.forClient()
						                   .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
				client = client.secure(spec -> spec.sslContext(http3SslContextSpec));
			}
			else {
				Http11SslContextSpec http11SslContextSpec =
						Http11SslContextSpec.forClient()
						                    .configure(builder -> builder.trustManager(InsecureTrustManagerFactory.INSTANCE));
				client = client.secure(spec -> spec.sslContext(http11SslContextSpec));
			}
		}

		if (HTTP2) {
			client = client.protocol(HttpProtocol.H2);
		}

		if (HTTP3) {
			client =
					client.protocol(HttpProtocol.HTTP3)
					      .http3Settings(spec -> spec.idleTimeout(Duration.ofSeconds(5))
					                                 .maxData(10000000)
					                                 .maxStreamDataBidirectionalLocal(1000000));
		}

		String response =
				client.post()
				      .uri("/echo")
				      .send(ByteBufFlux.fromString(Mono.just("echo")))
				      .responseContent()
				      .aggregate()
				      .asString()
				      .block();

		System.out.println("Response: " + response);
	}
}
