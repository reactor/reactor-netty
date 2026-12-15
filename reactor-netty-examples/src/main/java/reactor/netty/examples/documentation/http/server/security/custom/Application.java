/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.server.security.custom;

// tag::snippet-application[]
import reactor.netty.DisposableServer;
import reactor.netty.http.Http11SslContextSpec;
import reactor.netty.http.server.HttpServer;

import java.io.File;
import java.time.Duration;

public class Application {

	public static void main(String[] args) {
		File cert = new File("certificate.crt");
		File key = new File("private.key");

		Http11SslContextSpec http11SslContextSpec = Http11SslContextSpec.forServer(cert, key);

		DisposableServer server =
				HttpServer.create()
				          .secure(spec -> spec.sslContext(http11SslContextSpec)
				                              .handshakeTimeout(Duration.ofSeconds(30))         //<1>
				                              .closeNotifyFlushTimeout(Duration.ofSeconds(10))  //<2>
				                              .closeNotifyReadTimeout(Duration.ofSeconds(10)))  //<3>
				          .bindNow();

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]
