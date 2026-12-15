/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.authentication.token;

// tag::snippet-application[]
import io.netty.handler.codec.http.HttpHeaderNames;
import reactor.netty.http.client.HttpClient;

import java.net.SocketAddress;

public class Application {

	public static void main(String[] args) {
		HttpClient client =
				HttpClient.create()
				          .httpAuthentication(
				              (req, res) -> res.status().code() == 401, // <1>
				              (req, addr) -> { // <2>
				                  String token = generateAuthToken(addr);
				                  req.header(HttpHeaderNames.AUTHORIZATION, "Bearer " + token);
				              },
				              3 // <3>
				          );

		client.get()
		      .uri("https://example.com/")
		      .response()
		      .block();
	}

	/**
	 * Generates an authentication token for the given remote address.
	 * In production code, this would retrieve or generate a valid token.
	 */
	static String generateAuthToken(SocketAddress remoteAddress) {
		// Never hardcode tokens in production code.
		// The one below is just an example.
		return "sample-token-123";
	}
}
// end::snippet-application[]