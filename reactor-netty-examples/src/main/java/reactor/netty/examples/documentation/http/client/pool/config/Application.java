/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.pool.config;

// tag::snippet-application[]
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.time.Duration;

public class Application {

	public static void main(String[] args) {
		ConnectionProvider provider =
				ConnectionProvider.builder("custom")
				                  .maxConnections(50)
				                  .maxIdleTime(Duration.ofSeconds(20))           //<1>
				                  .maxLifeTime(Duration.ofSeconds(60))           //<2>
				                  .maxLifeTimeVariance(2.5)                      //<3>
				                  .pendingAcquireTimeout(Duration.ofSeconds(60)) //<4>
				                  .evictInBackground(Duration.ofSeconds(120))    //<5>
				                  .build();

		HttpClient client = HttpClient.create(provider);

		String response =
				client.get()
				      .uri("https://example.com/")
				      .responseContent()
				      .aggregate()
				      .asString()
				      .block();

		System.out.println("Response " + response);

		provider.disposeLater()
		        .block();
	}
}
// end::snippet-application[]
