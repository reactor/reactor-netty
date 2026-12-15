/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.quic.server.stream;

// tag::snippet-application[]
import io.netty.handler.codec.quic.InsecureQuicTokenHandler;
import io.netty.handler.codec.quic.QuicSslContext;
import io.netty.handler.codec.quic.QuicSslContextBuilder;
import reactor.netty.Connection;
import reactor.netty.quic.QuicServer;

import java.io.File;
import java.time.Duration;

public class Application {

	public static void main(String[] args) throws Exception {
		File cert = new File("an X.509 certificate chain file in PEM format");
		File key = new File("a PKCS#8 private key file in PEM format");

		QuicSslContext serverCtx =
				QuicSslContextBuilder.forServer(key, null, cert)
				                     .applicationProtocols("http/1.1")
				                     .build();

		Connection server =
				QuicServer.create()
				          .host("127.0.0.1")
				          .port(8080)
				          .tokenHandler(InsecureQuicTokenHandler.INSTANCE)
				          .secure(serverCtx)
				          .idleTimeout(Duration.ofSeconds(5))
				          .initialSettings(spec ->
				              spec.maxData(10000000)
				                  .maxStreamDataBidirectionalRemote(1000000)
				                  .maxStreamsBidirectional(100))
				          .handleStream((in, out) ->           //<1>
				              out.send(in.receive().retain())) //<2>
				          .bindNow();

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]