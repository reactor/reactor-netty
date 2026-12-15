/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.read;

// tag::snippet-application[]
import reactor.netty.http.client.HttpClient;

public class Application {

	public static void main(String[] args) {
		HttpClient client = HttpClient.create();

		client.get()
		      .uri("https://example.com/")
		      .responseContent() //<1>
		      .aggregate()       //<2>
		      .asString()        //<3>
		      .block();
	}
}
// end::snippet-application[]