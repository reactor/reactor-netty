/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import org.jspecify.annotations.Nullable;
import reactor.util.context.ContextView;

import java.net.SocketAddress;

/**
 * {@link AbstractWebSocketClientMetricsHandler} for collecting metrics on WebSocket {@link HttpClient} level.
 *
 * @author LivingLikeKrillin
 * @since 1.3.7
 */
final class WebSocketClientMetricsHandler extends AbstractWebSocketClientMetricsHandler {

	final WebSocketClientMetricsRecorder recorder;

	WebSocketClientMetricsHandler(WebSocketClientMetricsRecorder recorder,
			SocketAddress remoteAddress,
			@Nullable SocketAddress proxyAddress,
			String path,
			ContextView contextView,
			String method) {
		super(remoteAddress, proxyAddress, path, contextView, method);
		this.recorder = recorder;
	}

	@Override
	protected WebSocketClientMetricsRecorder recorder() {
		return recorder;
	}
}
