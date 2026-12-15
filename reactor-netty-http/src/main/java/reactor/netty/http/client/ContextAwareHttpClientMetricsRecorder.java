/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import reactor.netty.http.ContextAwareHttpMetricsRecorder;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

import java.net.SocketAddress;
import java.time.Duration;

/**
 * {@link ContextView} aware class for collecting metrics on HTTP client level.
 *
 * @author Violeta Georgieva
 * @since 1.0.8
 */
public abstract class ContextAwareHttpClientMetricsRecorder extends ContextAwareHttpMetricsRecorder
		implements HttpClientMetricsRecorder {

	/**
	 * Records the time that is spent in consuming incoming data.
	 *
	 * @param contextView The current {@link ContextView} associated with the Mono/Flux
	 * @param remoteAddress The remote peer
	 * @param uri The requested URI
	 * @param method The HTTP method
	 * @param status The HTTP status
	 * @param time The time in nanoseconds that is spent in consuming incoming data
	 */
	public abstract void recordDataReceivedTime(ContextView contextView, SocketAddress remoteAddress, String uri,
			String method, String status, Duration time);

	/**
	 * Records the time that is spent in consuming incoming data.
	 *
	 * @param contextView The current {@link ContextView} associated with the Mono/Flux
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri The requested URI
	 * @param method The HTTP method
	 * @param status The HTTP status
	 * @param time The time in nanoseconds that is spent in consuming incoming data
	 * @since 1.1.17
	 */
	public void recordDataReceivedTime(ContextView contextView, SocketAddress remoteAddress, SocketAddress proxyAddress,
			String uri, String method, String status, Duration time) {
		recordDataReceivedTime(contextView, remoteAddress, uri, method, status, time);
	}

	/**
	 * Records the time that is spent in sending outgoing data.
	 *
	 * @param contextView The current {@link ContextView} associated with the Mono/Flux
	 * @param remoteAddress The remote peer
	 * @param uri The requested URI
	 * @param method The HTTP method
	 * @param time The time in nanoseconds that is spent in sending outgoing data
	 */
	public abstract void recordDataSentTime(ContextView contextView, SocketAddress remoteAddress, String uri,
			String method, Duration time);

	/**
	 * Records the time that is spent in sending outgoing data.
	 *
	 * @param contextView The current {@link ContextView} associated with the Mono/Flux
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri The requested URI
	 * @param method The HTTP method
	 * @param time The time in nanoseconds that is spent in sending outgoing data
	 * @since 1.1.17
	 */
	public void recordDataSentTime(ContextView contextView, SocketAddress remoteAddress, SocketAddress proxyAddress,
			String uri, String method, Duration time) {
		recordDataSentTime(contextView, remoteAddress, uri, method, time);
	}

	/**
	 * Records the total time for the request/response.
	 *
	 * @param contextView The current {@link ContextView} associated with the Mono/Flux
	 * @param remoteAddress The remote peer
	 * @param uri The requested URI
	 * @param method The HTTP method
	 * @param status The HTTP status
	 * @param time The total time in nanoseconds for the request/response
	 */
	public abstract void recordResponseTime(ContextView contextView, SocketAddress remoteAddress, String uri, String method,
			String status, Duration time);

	/**
	 * Records the total time for the request/response.
	 *
	 * @param contextView The current {@link ContextView} associated with the Mono/Flux
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri The requested URI
	 * @param method The HTTP method
	 * @param status The HTTP status
	 * @param time The total time in nanoseconds for the request/response
	 * @since 1.1.17
	 */
	public void recordResponseTime(ContextView contextView, SocketAddress remoteAddress, SocketAddress proxyAddress,
			String uri, String method, String status, Duration time) {
		recordResponseTime(contextView, remoteAddress, uri, method, status, time);
	}

	/**
	 * Increments the number of the errors that have occurred.
	 *
	 * @param contextView The current {@link ContextView} associated with the Mono/Flux
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri The requested URI
	 * @since 1.1.17
	 */
	public void incrementErrorsCount(ContextView contextView, SocketAddress remoteAddress, SocketAddress proxyAddress, String uri) {
		incrementErrorsCount(contextView, remoteAddress, uri);
	}

	/**
	 * Records the amount of the data that is received, in bytes.
	 *
	 * @param contextView The current {@link ContextView} associated with the Mono/Flux
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri The requested URI
	 * @param bytes The amount of the data that is received, in bytes
	 * @since 1.1.17
	 */
	public void recordDataReceived(ContextView contextView, SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, long bytes) {
		recordDataReceived(contextView, remoteAddress, uri, bytes);
	}

	/**
	 * Records the amount of the data that is sent, in bytes.
	 *
	 * @param contextView The current {@link ContextView} associated with the Mono/Flux
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri The requested URI
	 * @param bytes The amount of the data that is sent, in bytes
	 * @since 1.1.17
	 */
	public void recordDataSent(ContextView contextView, SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, long bytes) {
		recordDataSent(contextView, remoteAddress, uri, bytes);
	}

	@Override
	public void recordDataReceivedTime(SocketAddress remoteAddress, String uri, String method, String status, Duration time) {
		recordDataReceivedTime(Context.empty(), remoteAddress, uri, method, status, time);
	}

	@Override
	public void recordDataReceivedTime(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, String method, String status, Duration time) {
		recordDataReceivedTime(Context.empty(), remoteAddress, proxyAddress, uri, method, status, time);
	}

	@Override
	public void recordDataSentTime(SocketAddress remoteAddress, String uri, String method, Duration time) {
		recordDataSentTime(Context.empty(), remoteAddress, uri, method, time);
	}

	@Override
	public void recordDataSentTime(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, String method, Duration time) {
		recordDataSentTime(Context.empty(), remoteAddress, proxyAddress, uri, method, time);
	}

	@Override
	public void recordResponseTime(SocketAddress remoteAddress, String uri, String method, String status, Duration time) {
		recordResponseTime(Context.empty(), remoteAddress, uri, method, status, time);
	}

	@Override
	public void recordResponseTime(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, String method, String status, Duration time) {
		recordResponseTime(Context.empty(), remoteAddress, proxyAddress, uri, method, status, time);
	}

	@Override
	public void recordDataReceived(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, long bytes) {
		recordDataReceived(Context.empty(), remoteAddress, proxyAddress, uri, bytes);
	}

	@Override
	public void recordDataSent(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri, long bytes) {
		recordDataSent(Context.empty(), remoteAddress, proxyAddress, uri, bytes);
	}

	@Override
	public void incrementErrorsCount(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri) {
		incrementErrorsCount(Context.empty(), remoteAddress, proxyAddress, uri);
	}
}
