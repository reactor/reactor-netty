/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.websocket.echo;

import io.netty.pkitesting.CertificateBuilder;
import io.netty.pkitesting.X509Bundle;
import reactor.netty.http.Http11SslContextSpec;
import reactor.netty.http.Http2SslContextSpec;
import reactor.netty.http.HttpProtocol;
import reactor.netty.http.server.HttpServer;

/**
 * A WebSocket server example that echoes incoming messages back to the client.
 *
 * @author Vineeth Yelagandula
 */
public final class WebsocketServer {

	static final boolean SECURE = System.getProperty("secure") != null;
	static final int PORT = Integer.parseInt(System.getProperty("port", SECURE ? "8443" : "8080"));
	static final boolean WIRETAP = System.getProperty("wiretap") != null;
	static final boolean HTTP2 = System.getProperty("http2") != null;

	public static void main(String[] args) throws Exception {
		HttpServer server =
				HttpServer.create()
				          .port(PORT)
				          .wiretap(WIRETAP)
				          .route(r -> r.ws("/ws",
				                  (inbound, outbound) -> outbound.send(inbound.receive().retain())));

		if (SECURE) {
			X509Bundle ssc = new CertificateBuilder()
					.subject("CN=localhost")
					.setIsCertificateAuthority(true)
					.buildSelfSigned();
			if (HTTP2) {
				Http2SslContextSpec http2SslContextSpec =
						Http2SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
				server = server.secure(spec -> spec.sslContext(http2SslContextSpec))
				               .protocol(HttpProtocol.H2)
				               .http2Settings(spec -> spec.connectProtocolEnabled(true));
			}
			else {
				Http11SslContextSpec http11SslContextSpec =
						Http11SslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
				server = server.secure(spec -> spec.sslContext(http11SslContextSpec));
			}
		}

		server.bindNow()
		      .onDispose()
		      .block();
	}
}
