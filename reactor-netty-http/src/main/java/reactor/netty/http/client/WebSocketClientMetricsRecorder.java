/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import java.net.SocketAddress;
import java.time.Duration;

/**
 * Interface for collecting metrics on WebSocket client level.
 *
 * @author LivingLikeKrillin
 * @since 1.3.7
 */
public interface WebSocketClientMetricsRecorder extends HttpClientMetricsRecorder {

	/**
	 * Records the time that is spent for the WebSocket handshake.
	 *
	 * @param remoteAddress The remote peer
	 * @param uri the requested URI
	 * @param status the WebSocket handshake status
	 * @param time the time that is spent for the handshake
	 */
	void recordWebSocketHandshakeTime(SocketAddress remoteAddress, String uri, String status, Duration time);

	/**
	 * Records the time that is spent for the WebSocket handshake.
	 *
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri the requested URI
	 * @param status the WebSocket handshake status
	 * @param time the time that is spent for the handshake
	 */
	default void recordWebSocketHandshakeTime(SocketAddress remoteAddress, SocketAddress proxyAddress, String uri,
			String status, Duration time) {
		recordWebSocketHandshakeTime(remoteAddress, uri, status, time);
	}

	/**
	 * Records the duration of the WebSocket connection.
	 *
	 * @param remoteAddress The remote peer
	 * @param uri the requested URI
	 * @param time the duration of the connection
	 */
	void recordWebSocketConnectionDuration(SocketAddress remoteAddress, String uri, Duration time);

	/**
	 * Records the duration of the WebSocket connection.
	 *
	 * @param remoteAddress The remote peer
	 * @param proxyAddress the proxy address
	 * @param uri the requested URI
	 * @param time the duration of the connection
	 */
	default void recordWebSocketConnectionDuration(SocketAddress remoteAddress, SocketAddress proxyAddress,
			String uri, Duration time) {
		recordWebSocketConnectionDuration(remoteAddress, uri, time);
	}
}
