/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.pool.metrics.http;

import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionPoolMetrics;
import reactor.netty.resources.ConnectionProvider;

import java.net.SocketAddress;
import java.util.concurrent.atomic.AtomicReference;

// tag::snippet-application[]
public class Application {

	public static void main(String[] args) {
		AtomicReference<ConnectionPoolMetrics> metrics = new AtomicReference<>();

		ConnectionProvider provider =
				ConnectionProvider.builder("custom")
				                  .maxConnections(50)
				                  .metrics(true, () -> new CustomHttpMeterRegistrar(metrics)) //<1>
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
		System.out.println("Acquired size " + metrics.get().acquiredSize());
		System.out.println("Idle size " + metrics.get().idleSize());
		System.out.println("Pending size " + metrics.get().pendingAcquireSize());

		provider.disposeLater()
		        .block();
	}

	static final class CustomHttpMeterRegistrar implements ConnectionProvider.MeterRegistrar {
		AtomicReference<ConnectionPoolMetrics> metrics;

		CustomHttpMeterRegistrar(AtomicReference<ConnectionPoolMetrics> metrics) {
			this.metrics = metrics;
		}

		@Override
		public void registerMetrics(String poolName, String id, SocketAddress remoteAddress, ConnectionPoolMetrics metrics) { //<2>
			this.metrics.set(metrics);
		}

		@Override
		public void deRegisterMetrics(String poolName, String id, SocketAddress remoteAddress) { //<3>
			// no op
		}
	}
}
// end::snippet-application[]
