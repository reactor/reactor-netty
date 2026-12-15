/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import io.netty.channel.Channel;
import org.jspecify.annotations.Nullable;
import reactor.util.context.ContextView;

import java.net.SocketAddress;
import java.time.Duration;

/**
 * {@link AbstractWebSocketClientMetricsHandler} that propagates
 * {@link reactor.util.context.ContextView}.
 *
 * @author LivingLikeKrillin
 * @since 1.3.7
 */
final class ContextAwareWebSocketClientMetricsHandler extends AbstractWebSocketClientMetricsHandler {

	final ContextAwareWebSocketClientMetricsRecorder recorder;

	ContextAwareWebSocketClientMetricsHandler(ContextAwareWebSocketClientMetricsRecorder recorder,
			SocketAddress remoteAddress,
			@Nullable SocketAddress proxyAddress,
			String path,
			ContextView contextView,
			String method) {
		super(remoteAddress, proxyAddress, path, contextView, method);
		this.recorder = recorder;
	}

	@Override
	protected ContextAwareWebSocketClientMetricsRecorder recorder() {
		return recorder;
	}

	@Override
	void recordHandshakeComplete(Channel channel, String status) {
		if (HANDSHAKE_FINALIZED.getAndSet(this, 1) != 0) {
			return;
		}
		Duration time = Duration.ofNanos(System.nanoTime() - handshakeStartTime);
		if (proxyAddress == null) {
			recorder.recordWebSocketHandshakeTime(contextView, remoteAddress, path, status, time);
		}
		else {
			recorder.recordWebSocketHandshakeTime(contextView, remoteAddress, proxyAddress, path, status, time);
		}
	}

	@Override
	void recordHandshakeFailure(Channel channel) {
		if (HANDSHAKE_FINALIZED.getAndSet(this, 1) != 0) {
			return;
		}
		Duration time = Duration.ofNanos(System.nanoTime() - handshakeStartTime);
		if (proxyAddress == null) {
			recorder.recordWebSocketHandshakeTime(contextView, remoteAddress, path, "ERROR", time);
		}
		else {
			recorder.recordWebSocketHandshakeTime(contextView, remoteAddress, proxyAddress, path, "ERROR", time);
		}
	}

	@Override
	protected void recordConnectionClosed() {
		Duration duration = Duration.ofNanos(System.nanoTime() - connectionStartTime);
		if (proxyAddress == null) {
			recorder.recordWebSocketConnectionDuration(contextView, remoteAddress, path, duration);
		}
		else {
			recorder.recordWebSocketConnectionDuration(contextView, remoteAddress, proxyAddress, path, duration);
		}
	}

	@Override
	protected void recordException() {
		if (proxyAddress == null) {
			recorder().incrementErrorsCount(contextView, remoteAddress, path);
		}
		else {
			recorder().incrementErrorsCount(contextView, remoteAddress, proxyAddress, path);
		}
	}

	@Override
	protected void recordWrite(long sentBytes, long sentTimeNanos) {
		Duration duration = Duration.ofNanos(System.nanoTime() - sentTimeNanos);
		if (proxyAddress == null) {
			recorder.recordDataSentTime(contextView, remoteAddress, path, method, duration);

			recorder.recordDataSent(contextView, remoteAddress, path, sentBytes);
		}
		else {
			recorder.recordDataSentTime(contextView, remoteAddress, proxyAddress, path, method, duration);

			recorder.recordDataSent(contextView, remoteAddress, proxyAddress, path, sentBytes);
		}
	}

	@Override
	protected void recordRead() {
		Duration duration = Duration.ofNanos(System.nanoTime() - dataReceivedTime);
		if (proxyAddress == null) {
			recorder.recordDataReceivedTime(contextView, remoteAddress, path, method, "n/a", duration);

			recorder.recordDataReceived(contextView, remoteAddress, path, dataReceived);
		}
		else {
			recorder.recordDataReceivedTime(contextView, remoteAddress, proxyAddress, path, method, "n/a", duration);

			recorder.recordDataReceived(contextView, remoteAddress, proxyAddress, path, dataReceived);
		}
		dataReceived = 0;
	}
}
