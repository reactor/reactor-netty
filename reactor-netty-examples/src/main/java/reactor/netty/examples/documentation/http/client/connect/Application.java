/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.connect;

// tag::snippet-application[]
import reactor.netty.http.client.HttpClient;

public class Application {

	public static void main(String[] args) {
		HttpClient client = HttpClient.create();  //<1>

		client.get()                       //<2>
		      .uri("https://example.com/") //<3>
		      .response()                  //<4>
		      .block();
	}
}
// end::snippet-application[]
