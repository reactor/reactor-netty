/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import reactor.netty.http.HttpMetricsRecorder;

import java.net.SocketAddress;
import java.time.Duration;

/**
 * Interface for collecting metrics on HTTP client level.
 *
 * @author Violeta Georgieva
 */
public interface HttpClientMetricsRecorder extends HttpMetricsRecorder {

	/**
	 * Records the time that is spent in consuming incoming data.
	 *
	 * @param remoteAddress The remote peer
	 * @param uri the requested URI
	 * @param method the HTTP method
	 * @param status the HTTP status
	 * @param time the time in nanoseconds that is spent in consuming incoming data
	 */
	void recordDataReceivedTime(SocketAddress remoteAddress, String uri, String method, String status, Duration time);

	/**
	 * Records the time that is spent in consuming incoming data.
	 *
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri the requested URI
	 * @param method the HTTP method
	 * @param status the HTTP status
	 * @param time the time in nanoseconds that is spent in consuming incoming data
	 * @since 1.1.17
	 */
	default void recordDataReceivedTime(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, String method, String status, Duration time) {
		recordDataReceivedTime(remoteAddress, uri, method, status, time);
	}

	/**
	 * Records the time that is spent in sending outgoing data.
	 *
	 * @param remoteAddress The remote peer
	 * @param uri the requested URI
	 * @param method the HTTP method
	 * @param time the time in nanoseconds that is spent in sending outgoing data
	 */
	void recordDataSentTime(SocketAddress remoteAddress, String uri, String method, Duration time);

	/**
	 * Records the time that is spent in sending outgoing data.
	 *
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri the requested URI
	 * @param method the HTTP method
	 * @param time the time in nanoseconds that is spent in sending outgoing data
	 * @since 1.1.17
	 */
	default void recordDataSentTime(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, String method, Duration time) {
		recordDataSentTime(remoteAddress, uri, method, time);
	}

	/**
	 * Records the total time for the request/response.
	 *
	 * @param remoteAddress The remote peer
	 * @param uri the requested URI
	 * @param method the HTTP method
	 * @param status the HTTP status
	 * @param time the total time in nanoseconds for the request/response
	 */
	void recordResponseTime(SocketAddress remoteAddress, String uri, String method, String status, Duration time);

	/**
	 * Records the total time for the request/response.
	 *
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri the requested URI
	 * @param method the HTTP method
	 * @param status the HTTP status
	 * @param time the total time in nanoseconds for the request/response
	 * @since 1.1.17
	 */
	default void recordResponseTime(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, String method, String status, Duration time) {
		recordResponseTime(remoteAddress, uri, method, status, time);
	}

	/**
	 * Records the amount of the data that is received, in bytes.
	 *
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri the requested URI
	 * @param bytes The amount of the data that is received, in bytes
	 * @since 1.1.17
	 */
	default void recordDataReceived(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, long bytes) {
		recordDataReceived(remoteAddress, uri, bytes);
	}

	/**
	 * Records the amount of the data that is sent, in bytes.
	 *
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri the requested URI
	 * @param bytes The amount of the data that is sent, in bytes
	 * @since 1.1.17
	 */
	default void recordDataSent(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, long bytes) {
		recordDataSent(remoteAddress, uri, bytes);
	}

	/**
	 * Increments the number of the errors that have occurred.
	 *
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri the requested URI
	 * @since 1.1.17
	 */
	default void incrementErrorsCount(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri) {
		incrementErrorsCount(remoteAddress, uri);
	}
}
