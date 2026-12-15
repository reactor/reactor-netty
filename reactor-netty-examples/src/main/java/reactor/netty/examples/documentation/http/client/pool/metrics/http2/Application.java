/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.pool.metrics.http2;

import reactor.netty.http.HttpProtocol;
import reactor.netty.http.client.HttpClient;
import reactor.netty.http.client.HttpConnectionPoolMetrics;
import reactor.netty.http.client.HttpMeterRegistrarAdapter;
import reactor.netty.resources.ConnectionProvider;

import java.net.SocketAddress;
import java.util.concurrent.atomic.AtomicReference;

// tag::snippet-application[]
public class Application {

	public static void main(String[] args) {
		AtomicReference<HttpConnectionPoolMetrics> metrics = new AtomicReference<>();

		ConnectionProvider provider =
				ConnectionProvider.builder("custom")
				                  .maxConnections(50)
				                  .metrics(true, () -> new CustomHttp2MeterRegistrar(metrics)) //<1>
				                  .build();

		HttpClient client = HttpClient.create(provider).protocol(HttpProtocol.H2);

		String response =
				client.get()
				      .uri("https://example.com/")
				      .responseContent()
				      .aggregate()
				      .asString()
				      .block();

		System.out.println("Response " + response);
		System.out.println("Active stream size " + metrics.get().activeStreamSize());
		System.out.println("Pending stream size " + metrics.get().pendingAcquireSize());

		provider.disposeLater()
		        .block();
	}

	static final class CustomHttp2MeterRegistrar extends HttpMeterRegistrarAdapter {
		AtomicReference<HttpConnectionPoolMetrics> metrics;

		CustomHttp2MeterRegistrar(AtomicReference<HttpConnectionPoolMetrics> metrics) {
			this.metrics = metrics;
		}

		@Override
		public void registerMetrics(String poolName, String id, SocketAddress remoteAddress, HttpConnectionPoolMetrics metrics) { //<2>
			this.metrics.set(metrics);
		}

		@Override
		public void deRegisterMetrics(String poolName, String id, SocketAddress remoteAddress) { //<3>
			// no op
		}
	}
}
// end::snippet-application[]
