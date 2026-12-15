/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import reactor.netty.resources.ConnectionPoolMetrics;

/**
 * Interface for collecting HTTP/2 or HTTP/3 specific connection pool metrics.
 * Extends the {@link ConnectionPoolMetrics} interface to include metrics
 * related to active HTTP/2 or HTTP/3 streams.
 *
 * @author raccoonback
 * @since 1.2.4
 */
public interface HttpConnectionPoolMetrics extends ConnectionPoolMetrics {

	/**
	 * Measure the current number of active HTTP/2 or HTTP/3 streams in the connection pool.
	 *
	 * @return the number of active HTTP/2 or HTTP/3 streams
	 */
	int activeStreamSize();
}
