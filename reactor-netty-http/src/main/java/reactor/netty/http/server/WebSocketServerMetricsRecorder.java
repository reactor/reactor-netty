/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import java.net.SocketAddress;
import java.time.Duration;

/**
 * Interface for collecting metrics on WebSocket server level.
 *
 * @author LivingLikeKrillin
 * @since 1.3.8
 */
public interface WebSocketServerMetricsRecorder extends HttpServerMetricsRecorder {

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
	 * Records the duration of the WebSocket connection.
	 *
	 * @param remoteAddress The remote peer
	 * @param uri the requested URI
	 * @param time the duration of the connection
	 */
	void recordWebSocketConnectionDuration(SocketAddress remoteAddress, String uri, Duration time);
}
