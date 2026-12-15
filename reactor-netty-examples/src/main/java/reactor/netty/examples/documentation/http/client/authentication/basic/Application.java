/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.authentication.basic;

// tag::snippet-application[]
import io.netty.handler.codec.http.HttpHeaderNames;
import reactor.netty.http.client.HttpClient;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class Application {

	public static void main(String[] args) {
		HttpClient client =
				HttpClient.create()
				          .httpAuthentication(
				              (req, res) -> res.status().code() == 401, // <1>
				              (req, addr) -> { // <2>
				                  // Never hardcode credentials in production code.
				                  // The one below is just an example.
				                  String credentials = "username:password";
				                  String encodedCredentials = Base64.getEncoder()
				                      .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
				                  req.header(HttpHeaderNames.AUTHORIZATION, "Basic " + encodedCredentials);
				              } // <3>
				          );

		client.get()
		      .uri("https://example.com/")
		      .response()
		      .block();
	}
}
// end::snippet-application[]