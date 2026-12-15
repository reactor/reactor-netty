/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.tcp.discard;

import io.netty.pkitesting.CertificateBuilder;
import io.netty.pkitesting.X509Bundle;
import reactor.netty.tcp.TcpServer;
import reactor.netty.tcp.TcpSslContextSpec;

/**
 * A TCP server that discards the received data.
 *
 * @author Violeta Georgieva
 */
public final class DiscardServer {

	static final boolean SECURE = System.getProperty("secure") != null;
	static final int PORT = Integer.parseInt(System.getProperty("port", SECURE ? "8443" : "8080"));
	static final boolean WIRETAP = System.getProperty("wiretap") != null;

	public static void main(String[] args) throws Exception {
		TcpServer server =
				TcpServer.create()
				         .port(PORT)
				         .wiretap(WIRETAP)
				         .handle((in, out) -> {
				             // Discards the incoming data and releases the buffers
				             in.receive().subscribe();
				             return out.neverComplete();
				         });

		if (SECURE) {
			X509Bundle ssc = new CertificateBuilder().subject("CN=localhost").setIsCertificateAuthority(true).buildSelfSigned();
			TcpSslContextSpec tcpSslContextSpec = TcpSslContextSpec.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem());
			server = server.secure(
					spec -> spec.sslContext(tcpSslContextSpec));
		}

		server.bindNow()
		      .onDispose()
		      .block();
	}
}
