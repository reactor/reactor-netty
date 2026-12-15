/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import reactor.util.context.Context;
import reactor.util.context.ContextView;

import java.net.SocketAddress;
import java.time.Duration;

/**
 * {@link ContextView} aware class for collecting metrics on WebSocket server level.
 *
 * @author LivingLikeKrillin
 * @since 1.3.8
 */
public abstract class ContextAwareWebSocketServerMetricsRecorder extends ContextAwareHttpServerMetricsRecorder
		implements WebSocketServerMetricsRecorder {

	/**
	 * Records the time that is spent for the WebSocket handshake.
	 *
	 * @param contextView The current {@link ContextView} associated with the Mono/Flux
	 * @param remoteAddress The remote peer
	 * @param uri the requested URI
	 * @param status the WebSocket handshake status
	 * @param time the time in nanoseconds that is spent for the handshake
	 */
	public abstract void recordWebSocketHandshakeTime(ContextView contextView, SocketAddress remoteAddress, String uri,
			String status, Duration time);

	@Override
	public void recordWebSocketHandshakeTime(SocketAddress remoteAddress, String uri, String status, Duration time) {
		recordWebSocketHandshakeTime(Context.empty(), remoteAddress, uri, status, time);
	}

	/**
	 * Records the duration of the WebSocket connection.
	 *
	 * @param contextView The current {@link ContextView} associated with the Mono/Flux
	 * @param remoteAddress The remote peer
	 * @param uri the requested URI
	 * @param time the duration of the connection
	 */
	public abstract void recordWebSocketConnectionDuration(ContextView contextView, SocketAddress remoteAddress,
			String uri, Duration time);

	@Override
	public void recordWebSocketConnectionDuration(SocketAddress remoteAddress, String uri, Duration time) {
		recordWebSocketConnectionDuration(Context.empty(), remoteAddress, uri, time);
	}
}
