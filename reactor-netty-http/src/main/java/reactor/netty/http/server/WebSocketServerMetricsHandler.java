/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import reactor.util.context.ContextView;

import java.net.SocketAddress;

/**
 * {@link AbstractWebSocketServerMetricsHandler} for collecting metrics on WebSocket {@link HttpServer} level.
 *
 * @author LivingLikeKrillin
 * @since 1.3.8
 */
final class WebSocketServerMetricsHandler extends AbstractWebSocketServerMetricsHandler {

	final WebSocketServerMetricsRecorder recorder;

	WebSocketServerMetricsHandler(WebSocketServerMetricsRecorder recorder,
			SocketAddress remoteAddress,
			String path,
			ContextView contextView,
			String method) {
		super(remoteAddress, path, contextView, method);
		this.recorder = recorder;
	}

	@Override
	protected WebSocketServerMetricsRecorder recorder() {
		return recorder;
	}
}
