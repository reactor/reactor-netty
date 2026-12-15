/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import reactor.netty.resources.ConnectionPoolMetrics;
import reactor.netty.resources.ConnectionProvider;

import java.net.SocketAddress;

/**
 * An abstract adapter class for registering HTTP/2 or HTTP/3 specific metrics in a connection pool.
 * This class implements the {@link ConnectionProvider.MeterRegistrar} interface and provides
 * methods to register and deregister metrics specific to HTTP/2 or HTTP/3 connections.
 * <p>
 * This is useful for monitoring and managing the performance of HTTP/2 or HTTP/3 connections in a pool.
 *
 * @author raccoonback
 * @since 1.2.4
 */
public abstract class HttpMeterRegistrarAdapter implements ConnectionProvider.MeterRegistrar {

	/**
	 * Registers metrics for a connection pool. If the provided metrics are an instance of
	 * {@link HttpConnectionPoolMetrics}, it delegates the call to the abstract method
	 * {@link #registerMetrics(String, String, SocketAddress, HttpConnectionPoolMetrics)}.
	 *
	 * @param poolName      the name of the connection pool
	 * @param id            the identifier of the connection pool
	 * @param remoteAddress the remote address of the connection pool
	 * @param metrics       the metrics to be registered
	 */
	@Override
	public void registerMetrics(String poolName, String id, SocketAddress remoteAddress, ConnectionPoolMetrics metrics) {
		if (metrics instanceof HttpConnectionPoolMetrics) {
			registerMetrics(poolName, id, remoteAddress, (HttpConnectionPoolMetrics) metrics);
		}
	}

	/**
	 * Registers HTTP/2 or HTTP/3 specific metrics for a connection pool.
	 *
	 * @param poolName      the name of the connection pool
	 * @param id            the identifier of the connection pool
	 * @param remoteAddress the remote address of the connection pool
	 * @param metrics       the HTTP/2 or HTTP/3 specific metrics to be registered
	 */
	protected abstract void registerMetrics(String poolName, String id, SocketAddress remoteAddress, HttpConnectionPoolMetrics metrics);
}
