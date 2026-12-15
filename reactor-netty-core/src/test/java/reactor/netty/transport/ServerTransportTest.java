/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.transport;

import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.logging.LoggingHandler;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.channel.ChannelMetricsRecorder;
import reactor.netty.resources.LoopResources;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * This test class verifies {@link ServerTransport}.
 *
 * @author Violeta Georgieva
 */
class ServerTransportTest {

	@Test
	void testBindMonoEmpty() {
		assertThatExceptionOfType(NullPointerException.class)
				.isThrownBy(() -> new TestServerTransport(Mono.empty()).bindNow(Duration.ofMillis(Long.MAX_VALUE)));
	}

	@Test
	void testBindTimeout() {
		assertThatExceptionOfType(IllegalStateException.class)
				.isThrownBy(() -> new TestServerTransport(Mono.never()).bindNow(Duration.ofMillis(1)));
	}

	@Test
	void testBindTimeoutLongOverflow() {
		assertThatExceptionOfType(ArithmeticException.class)
				.isThrownBy(() -> new TestServerTransport(Mono.never()).bindNow(Duration.ofMillis(Long.MAX_VALUE)));
	}

	@Test
	void testDisposeTimeout() {
		assertThatExceptionOfType(IllegalStateException.class)
				.isThrownBy(() -> new TestServerTransport(Mono.just(EmbeddedChannel::new)).bindNow().disposeNow(Duration.ofMillis(1)));
	}

	@Test
	void testDisposeTimeoutLongOverflow() {
		assertThatExceptionOfType(ArithmeticException.class)
				.isThrownBy(() -> new TestServerTransport(Mono.just(EmbeddedChannel::new)).bindNow().disposeNow(Duration.ofMillis(Long.MAX_VALUE)));
	}

	static final class TestServerTransport extends ServerTransport<TestServerTransport, TestServerTransportConfig> {

		final Mono<? extends DisposableServer> bind;

		TestServerTransport(Mono<? extends DisposableServer> bind) {
			this.bind = bind;
		}

		@Override
		public Mono<? extends DisposableServer> bind() {
			return bind;
		}

		@Override
		@SuppressWarnings("NullAway")
		public TestServerTransportConfig configuration() {
			// Deliberately suppress "NullAway" for testing purposes
			return null;
		}

		@Override
		@SuppressWarnings("NullAway")
		protected TestServerTransport duplicate() {
			// Deliberately suppress "NullAway" for testing purposes
			return null;
		}
	}

	static final class TestServerTransportConfig extends ServerTransportConfig<TestServerTransportConfig> {

		TestServerTransportConfig(ServerTransportConfig<TestServerTransportConfig> parent) {
			super(parent);
		}

		@Override
		@SuppressWarnings("NullAway")
		protected LoggingHandler defaultLoggingHandler() {
			// Deliberately suppress "NullAway" for testing purposes
			return null;
		}

		@Override
		@SuppressWarnings("NullAway")
		protected LoopResources defaultLoopResources() {
			// Deliberately suppress "NullAway" for testing purposes
			return null;
		}

		@Override
		@SuppressWarnings("NullAway")
		protected ChannelMetricsRecorder defaultMetricsRecorder() {
			// Deliberately suppress "NullAway" for testing purposes
			return null;
		}
	}
}
