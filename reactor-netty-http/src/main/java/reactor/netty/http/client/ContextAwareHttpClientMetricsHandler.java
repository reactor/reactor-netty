/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import org.jspecify.annotations.Nullable;
import reactor.util.context.ContextView;

import java.net.SocketAddress;
import java.time.Duration;
import java.util.function.Function;

import static java.util.Objects.requireNonNull;

/**
 * {@link AbstractHttpClientMetricsHandler} that propagates {@link ContextView}.
 *
 * @author Violeta Georgieva
 * @since 1.0.8
 */
final class ContextAwareHttpClientMetricsHandler extends AbstractHttpClientMetricsHandler {

	final ContextAwareHttpClientMetricsRecorder recorder;

	ContextAwareHttpClientMetricsHandler(ContextAwareHttpClientMetricsRecorder recorder,
			SocketAddress remoteAddress,
			@Nullable SocketAddress proxyAddress,
			@Nullable Function<String, String> uriTagValue) {
		super(remoteAddress, proxyAddress, uriTagValue);
		this.recorder = recorder;
	}

	ContextAwareHttpClientMetricsHandler(ContextAwareHttpClientMetricsHandler copy) {
		super(copy);
		this.recorder = copy.recorder;
	}

	@Override
	protected ContextAwareHttpClientMetricsRecorder recorder() {
		return recorder;
	}

	@Override
	protected void recordException(ChannelHandlerContext ctx) {
		if (contextView != null) {
			if (proxyAddress == null) {
				recorder().incrementErrorsCount(contextView, remoteAddress, requireNonNull(path));
			}
			else {
				recorder().incrementErrorsCount(contextView, remoteAddress, proxyAddress, requireNonNull(path));
			}
		}
		else {
			super.recordException(ctx);
		}
	}

	@Override
	protected void recordWrite() {
		if (contextView != null) {
			if (proxyAddress == null) {
				recorder.recordDataSentTime(contextView, remoteAddress, requireNonNull(path), requireNonNull(method),
						Duration.ofNanos(System.nanoTime() - dataSentTime));

				recorder.recordDataSent(contextView, remoteAddress, path, dataSent);
			}
			else {
				recorder.recordDataSentTime(contextView, remoteAddress, proxyAddress, requireNonNull(path), requireNonNull(method),
						Duration.ofNanos(System.nanoTime() - dataSentTime));

				recorder.recordDataSent(contextView, remoteAddress, proxyAddress, path, dataSent);
			}
		}
		else {
			super.recordWrite();
		}
	}

	@Override
	protected void recordRead(Channel channel) {
		if (contextView != null) {
			if (proxyAddress == null) {
				recorder.recordDataReceivedTime(contextView, remoteAddress, requireNonNull(path), requireNonNull(method), requireNonNull(status),
						Duration.ofNanos(System.nanoTime() - dataReceivedTime));

				recorder.recordResponseTime(contextView, remoteAddress, path, method, status,
						Duration.ofNanos(System.nanoTime() - dataSentTime));

				recorder.recordDataReceived(contextView, remoteAddress, path, dataReceived);
			}
			else {
				recorder.recordDataReceivedTime(contextView, remoteAddress, proxyAddress, requireNonNull(path), requireNonNull(method), requireNonNull(status),
						Duration.ofNanos(System.nanoTime() - dataReceivedTime));

				recorder.recordResponseTime(contextView, remoteAddress, proxyAddress, path, method, status,
						Duration.ofNanos(System.nanoTime() - dataSentTime));

				recorder.recordDataReceived(contextView, remoteAddress, proxyAddress, path, dataReceived);
			}
		}
		else {
			super.recordRead(channel);
		}
	}
}
