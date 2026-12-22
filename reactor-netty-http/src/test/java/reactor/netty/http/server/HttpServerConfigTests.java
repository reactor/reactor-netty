/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import org.junit.jupiter.api.Test;
import reactor.netty.http.Http2SettingsSpec;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class HttpServerConfigTests {

	@Test
	void http2SettingsEvaluatesMaxConcurrentStreamsSupplierForEachNewConnection() {
		AtomicLong maxConcurrentStreams = new AtomicLong(10);
		Http2SettingsSpec http2SettingsSpec = Http2SettingsSpec.builder()
				.maxConcurrentStreamsSupplier(maxConcurrentStreams::get)
				.build();

		assertThat(HttpServerConfig.http2Settings(http2SettingsSpec).maxConcurrentStreams()).isEqualTo(10);

		maxConcurrentStreams.set(20);
		assertThat(HttpServerConfig.http2Settings(http2SettingsSpec).maxConcurrentStreams()).isEqualTo(20);
	}

	@Test
	void http2SettingsCapsSuppliedMaxConcurrentStreamsWithMaxStreams() {
		AtomicLong maxConcurrentStreams = new AtomicLong(20);
		Http2SettingsSpec http2SettingsSpec = Http2SettingsSpec.builder()
				.maxConcurrentStreamsSupplier(maxConcurrentStreams::get)
				.maxStreams(10)
				.build();

		assertThat(HttpServerConfig.http2Settings(http2SettingsSpec).maxConcurrentStreams()).isEqualTo(10);

		maxConcurrentStreams.set(5);
		assertThat(HttpServerConfig.http2Settings(http2SettingsSpec).maxConcurrentStreams()).isEqualTo(5);
	}
}
