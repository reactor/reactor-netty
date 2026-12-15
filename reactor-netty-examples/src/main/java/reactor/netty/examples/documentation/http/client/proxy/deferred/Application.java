/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.proxy.deferred;

// tag::snippet-application[]
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import reactor.netty.transport.ProxyProvider;

public class Application {

	public static void main(String[] args) {
		HttpClient client =
				HttpClient.create()
				          .proxyWhen((httpClientConfig, spec) -> {    // only applied
				              if (httpClientConfig.uri().startsWith("https://example.com")) {
				                  return Mono.justOrEmpty(
				                          spec.type(ProxyProvider.Proxy.HTTP)
				                              .host("proxy")
				                              .port(8080)
				                              .nonProxyHosts("localhost")
				                              .connectTimeoutMillis(20_000));
				              }

				              return Mono.empty();
				          })
				          .proxy(spec -> spec.type(ProxyProvider.Proxy.HTTP)
				                             .host("ignored-proxy-domain")
				                             .port(9000)
				                             .connectTimeoutMillis(20_000))   // ignored
				          .noProxy(); // ignored

		String response =
				client.get()
				      .uri("https://example.com/")
				      .responseContent()
				      .aggregate()
				      .asString()
				      .block();

		System.out.println("Response " + response);
	}
}
// end::snippet-application[]
