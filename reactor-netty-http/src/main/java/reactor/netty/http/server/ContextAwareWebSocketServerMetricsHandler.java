/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import io.netty.channel.Channel;
import org.jspecify.annotations.Nullable;
import reactor.util.context.ContextView;

import java.net.SocketAddress;
import java.time.Duration;

/**
 * {@link AbstractWebSocketServerMetricsHandler} that propagates
 * {@link reactor.util.context.ContextView}.
 *
 * @author LivingLikeKrillin
 * @since 1.3.8
 */
final class ContextAwareWebSocketServerMetricsHandler extends AbstractWebSocketServerMetricsHandler {

	final ContextAwareWebSocketServerMetricsRecorder recorder;

	boolean contextViewAvailable;
	@Nullable String handshakeStatus;
	@Nullable Duration handshakeTime;

	ContextAwareWebSocketServerMetricsHandler(ContextAwareWebSocketServerMetricsRecorder recorder,
			SocketAddress remoteAddress,
			String path,
			ContextView contextView,
			String method) {
		super(remoteAddress, path, contextView, method);
		this.recorder = recorder;
	}

	@Override
	protected ContextAwareWebSocketServerMetricsRecorder recorder() {
		return recorder;
	}

	@Override
	void recordHandshakeComplete(Channel channel, String status) {
		if (handshakeFinalized) {
			return;
		}
		handshakeFinalized = true;
		handshakeTime = Duration.ofNanos(System.nanoTime() - handshakeStartTime);
		handshakeStatus = status;
		recordHandshake();
	}

	@Override
	void recordHandshakeFailure(Channel channel) {
		recordHandshakeComplete(channel, "ERROR");
	}

	void contextView(ContextView contextView) {
		this.contextView = contextView;
		contextViewAvailable = true;
		recordHandshake();
	}

	void recordHandshake() {
		// The handshake can finish before subscription supplies the context. Keep its original duration.
		if (contextViewAvailable && handshakeStatus != null && handshakeTime != null) {
			String status = handshakeStatus;
			Duration time = handshakeTime;
			handshakeStatus = null;
			handshakeTime = null;
			recorder.recordWebSocketHandshakeTime(contextView, remoteAddress, path, status, time);
		}
	}

	@Override
	void recordPendingHandshake() {
		// The upgrade is never subscribed, record the pending handshake with the available context
		contextViewAvailable = true;
		recordHandshake();
	}

	@Override
	protected void recordConnectionClosed() {
		Duration duration = Duration.ofNanos(System.nanoTime() - connectionStartTime);
		recorder.recordWebSocketConnectionDuration(contextView, remoteAddress, path, duration);
	}

	@Override
	protected void recordException() {
		recorder().incrementErrorsCount(contextView, remoteAddress, path);
	}

	@Override
	protected void recordWrite(SocketAddress address, long sentBytes, long sentTimeNanos) {
		Duration duration = Duration.ofNanos(System.nanoTime() - sentTimeNanos);
		recorder.recordDataSentTime(contextView, path, method, "n/a", duration);

		recorder.recordDataSent(contextView, address, path, sentBytes);
	}

	@Override
	protected void recordRead(SocketAddress address) {
		Duration duration = Duration.ofNanos(System.nanoTime() - dataReceivedTime);
		recorder.recordDataReceivedTime(contextView, path, method, duration);

		recorder.recordDataReceived(contextView, address, path, dataReceived);
		dataReceived = 0;
	}
}
