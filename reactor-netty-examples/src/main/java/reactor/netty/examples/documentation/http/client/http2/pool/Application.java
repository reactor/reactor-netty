/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.http2.pool;

// tag::snippet-application[]
import reactor.netty.http.HttpProtocol;
import reactor.netty.http.client.Http2AllocationStrategy;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

public class Application {

	public static void main(String[] args) {
		ConnectionProvider provider =
				ConnectionProvider.builder("custom")
				                  .allocationStrategy(
				                      Http2AllocationStrategy.builder()
				                                             .maxConnections(20)                //<1>
				                                             .minConnections(5)                 //<2>
				                                             .maxConcurrentStreams(50)          //<3>
				                                             .build())
				                  .build();

		HttpClient client =
				HttpClient.create(provider)
				          .protocol(HttpProtocol.H2)
				          .secure();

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
