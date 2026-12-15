/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import org.jspecify.annotations.Nullable;

import java.util.function.Function;

/**
 * {@link AbstractHttpServerMetricsHandler} for collecting metrics on {@link HttpServer} level.
 *
 * @author Violeta Georgieva
 */
final class HttpServerMetricsHandler extends AbstractHttpServerMetricsHandler {

	final HttpServerMetricsRecorder recorder;

	HttpServerMetricsHandler(
			HttpServerMetricsRecorder recorder,
			@Nullable Function<String, String> methodTagValue,
			@Nullable Function<String, String> uriTagValue) {
		super(methodTagValue, uriTagValue);
		this.recorder = recorder;
	}

	HttpServerMetricsHandler(HttpServerMetricsHandler copy) {
		super(copy);
		this.recorder = copy.recorder;
	}

	@Override
	protected HttpServerMetricsRecorder recorder() {
		return recorder;
	}
}
