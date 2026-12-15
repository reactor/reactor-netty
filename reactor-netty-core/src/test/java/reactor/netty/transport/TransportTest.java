/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.transport;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.Charset;
import java.util.Collections;
import java.util.Map;

import io.netty.channel.Channel;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.handler.logging.ByteBufFormat;
import io.netty.handler.logging.LogLevel;
import io.netty.handler.logging.LoggingHandler;
import org.junit.jupiter.api.Test;
import reactor.netty.ChannelPipelineConfigurer;
import reactor.netty.ConnectionObserver;
import reactor.netty.channel.ChannelMetricsRecorder;
import reactor.netty.transport.logging.AdvancedByteBufFormat;
import reactor.netty.resources.LoopResources;

/**
 * This test class verifies {@link Transport}.
 *
 * @author Violeta Georgieva
 */
class TransportTest {

	@Test
	void testWiretap() {
		TestTransportConfig config = new TestTransportConfig(Collections.emptyMap());
		TestTransport transport = new TestTransport(config);

		doTestWiretap(transport.wiretap(true), LogLevel.DEBUG, ByteBufFormat.HEX_DUMP);
		doTestWiretap(transport.wiretap("category"), LogLevel.DEBUG, ByteBufFormat.HEX_DUMP);
		doTestWiretap(transport.wiretap("category", LogLevel.DEBUG), LogLevel.DEBUG, ByteBufFormat.HEX_DUMP);
		doTestWiretap(transport.wiretap("category", LogLevel.INFO), LogLevel.INFO, ByteBufFormat.HEX_DUMP);
		doTestWiretap(
			transport.wiretap("category", LogLevel.INFO, AdvancedByteBufFormat.HEX_DUMP),
			LogLevel.INFO,
			ByteBufFormat.HEX_DUMP);
		doTestWiretap(
			transport.wiretap("category", LogLevel.DEBUG, AdvancedByteBufFormat.SIMPLE),
			LogLevel.DEBUG,
			ByteBufFormat.SIMPLE);

		doTestWiretapForTextualLogger(
			transport.wiretap("category", LogLevel.DEBUG, AdvancedByteBufFormat.TEXTUAL), LogLevel.DEBUG);
		doTestWiretapForTextualLogger(
			transport.wiretap("category", LogLevel.DEBUG, AdvancedByteBufFormat.TEXTUAL, Charset.defaultCharset()), LogLevel.DEBUG);
	}

	private static void doTestWiretap(TestTransport transport, LogLevel expectedLevel, ByteBufFormat expectedFormat) {
		LoggingHandler loggingHandler = transport.config.loggingHandler;

		assertThat(loggingHandler).isNotNull();
		assertThat(loggingHandler.level()).isSameAs(expectedLevel);
		assertThat(loggingHandler.byteBufFormat()).isSameAs(expectedFormat);
	}

	private static void doTestWiretapForTextualLogger(TestTransport transport, LogLevel expectedLevel) {
		LoggingHandler loggingHandler = transport.config.loggingHandler;

		assertThat(loggingHandler).isNotNull().hasFieldOrProperty("charset");
		assertThat(loggingHandler.level()).isSameAs(expectedLevel);
	}

	static final class TestTransport extends Transport<TestTransport, TestTransportConfig> {

		final TestTransportConfig config;

		TestTransport(TestTransportConfig config) {
			this.config = config;
		}

		@Override
		public TestTransportConfig configuration() {
			return config;
		}

		@Override
		protected TestTransport duplicate() {
			return new TestTransport(new TestTransportConfig(config));
		}

	}

	static final class TestTransportConfig extends TransportConfig {

		static final LoggingHandler LOGGING_HANDLER =
			AdvancedByteBufFormat.HEX_DUMP
					.toLoggingHandler(TestTransport.class.getName(), LogLevel.DEBUG, Charset.defaultCharset());

		TestTransportConfig(Map<ChannelOption<?>, ?> options) {
			super(options);
		}

		TestTransportConfig(TransportConfig parent) {
			super(parent);
		}

		@Override
		@SuppressWarnings("NullAway")
		protected Class<? extends Channel> channelType(boolean isDomainSocket) {
			// Deliberately suppress "NullAway" for testing purposes
			return null;
		}

		@Override
		@SuppressWarnings("NullAway")
		protected ConnectionObserver defaultConnectionObserver() {
			// Deliberately suppress "NullAway" for testing purposes
			return null;
		}

		@Override
		protected LoggingHandler defaultLoggingHandler() {
			return LOGGING_HANDLER;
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

		@Override
		@SuppressWarnings("NullAway")
		protected ChannelPipelineConfigurer defaultOnChannelInit() {
			// Deliberately suppress "NullAway" for testing purposes
			return null;
		}

		@Override
		@SuppressWarnings("NullAway")
		protected EventLoopGroup eventLoopGroup() {
			// Deliberately suppress "NullAway" for testing purposes
			return null;
		}

	}

}
