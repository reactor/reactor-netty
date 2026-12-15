/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.address;

// tag::snippet-application[]
import reactor.netty.http.client.HttpClient;

public class Application {

	public static void main(String[] args) {
		HttpClient client =
				HttpClient.create()
				          .host("example.com") //<1>
				          .port(80);           //<2>

		client.get()
		      .uri("/")
		      .response()
		      .block();
	}
}
// end::snippet-application[]
