/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.quic.client.security;

// tag::snippet-application[]
import io.netty.handler.codec.quic.QuicSslContext;
import io.netty.handler.codec.quic.QuicSslContextBuilder;
import reactor.netty.Connection;
import reactor.netty.quic.QuicClient;

public class Application {

	public static void main(String[] args) {
		QuicSslContext clientCtx =
				QuicSslContextBuilder.forClient()
				                     .applicationProtocols("http/1.1")
				                     .build();

		Connection connection =
				QuicClient.create()
				          .secure(clientCtx) //<1>
				          .connectNow();

		connection.onDispose()
		          .block();
	}
}
// end::snippet-application[]