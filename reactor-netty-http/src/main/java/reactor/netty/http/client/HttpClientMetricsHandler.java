/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import org.jspecify.annotations.Nullable;

import java.net.SocketAddress;
import java.util.function.Function;

/**
 * {@link AbstractHttpClientMetricsHandler} for collecting metrics on {@link HttpClient} level.
 *
 * @author Violeta Georgieva
 */
final class HttpClientMetricsHandler extends AbstractHttpClientMetricsHandler {

	final HttpClientMetricsRecorder recorder;

	HttpClientMetricsHandler(HttpClientMetricsRecorder recorder,
			SocketAddress remoteAddress,
			@Nullable SocketAddress proxyAddress,
			@Nullable Function<String, String> uriTagValue) {
		super(remoteAddress, proxyAddress, uriTagValue);
		this.recorder = recorder;
	}

	HttpClientMetricsHandler(HttpClientMetricsHandler copy) {
		super(copy);
		this.recorder = copy.recorder;
	}

	@Override
	protected HttpClientMetricsRecorder recorder() {
		return recorder;
	}
}
