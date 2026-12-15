/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.transport.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static reactor.netty.transport.logging.AdvancedByteBufFormat.HEX_DUMP;
import static reactor.netty.transport.logging.AdvancedByteBufFormat.SIMPLE;
import static reactor.netty.transport.logging.AdvancedByteBufFormat.TEXTUAL;

import java.nio.charset.Charset;

import org.junit.jupiter.api.Test;

import io.netty.handler.logging.LogLevel;
import io.netty.handler.logging.LoggingHandler;

class AdvancedByteBufFormatTest {

	@Test
	void createSimpleLoggingHandler() {
		final LoggingHandler loggingHandler =
			SIMPLE.toLoggingHandler(
				AdvancedByteBufFormatTest.class.toString(),
				LogLevel.DEBUG,
				Charset.defaultCharset());

		assertThat(loggingHandler).isInstanceOf(LoggingHandler.class);
		assertThat(loggingHandler.byteBufFormat()).isSameAs(io.netty.handler.logging.ByteBufFormat.SIMPLE);
	}

	@Test
	void createHexDumpLoggingHandler() {
		final LoggingHandler loggingHandler =
			HEX_DUMP.toLoggingHandler(
				AdvancedByteBufFormatTest.class.toString(),
				LogLevel.DEBUG,
				Charset.defaultCharset());

		assertThat(loggingHandler).isInstanceOf(LoggingHandler.class);
		assertThat(loggingHandler.byteBufFormat()).isSameAs(io.netty.handler.logging.ByteBufFormat.HEX_DUMP);
	}

	@Test
	void createTextualLoggingHandler() {
		final LoggingHandler loggingHandler =
			TEXTUAL.toLoggingHandler(
				AdvancedByteBufFormatTest.class.toString(),
				LogLevel.DEBUG,
				Charset.defaultCharset());

		assertThat(loggingHandler).isInstanceOf(ReactorNettyLoggingHandler.class);
	}

	@Test
	@SuppressWarnings("NullAway")
	void simpleToLoggingHandlerBadValues() {
		// Deliberately suppress "NullAway" for testing purposes
		assertThatExceptionOfType(NullPointerException.class)
				.isThrownBy(() -> SIMPLE.toLoggingHandler(null, LogLevel.DEBUG, Charset.defaultCharset()))
				.withMessage("name");

		// Deliberately suppress "NullAway" for testing purposes
		assertThatExceptionOfType(NullPointerException.class)
				.isThrownBy(() -> SIMPLE.toLoggingHandler("name", null, Charset.defaultCharset()))
				.withMessage("level");
	}

	@Test
	@SuppressWarnings("NullAway")
	void hexdumpToLoggingHandlerBadValues() {
		// Deliberately suppress "NullAway" for testing purposes
		assertThatExceptionOfType(NullPointerException.class)
				.isThrownBy(() -> HEX_DUMP.toLoggingHandler(null, LogLevel.DEBUG, Charset.defaultCharset()))
				.withMessage("name");

		// Deliberately suppress "NullAway" for testing purposes
		assertThatExceptionOfType(NullPointerException.class)
				.isThrownBy(() -> HEX_DUMP.toLoggingHandler("name", null, Charset.defaultCharset()))
				.withMessage("level");
	}

	@Test
	@SuppressWarnings("NullAway")
	void textualToLoggingHandlerBadValues() {
		// Deliberately suppress "NullAway" for testing purposes
		assertThatExceptionOfType(NullPointerException.class)
				.isThrownBy(() -> TEXTUAL.toLoggingHandler(null, LogLevel.DEBUG, Charset.defaultCharset()))
				.withMessage("name");

		// Deliberately suppress "NullAway" for testing purposes
		assertThatExceptionOfType(NullPointerException.class)
				.isThrownBy(() -> TEXTUAL.toLoggingHandler("name", null, Charset.defaultCharset()))
				.withMessage("level");

		// Deliberately suppress "NullAway" for testing purposes
		assertThatExceptionOfType(NullPointerException.class)
				.isThrownBy(() -> TEXTUAL.toLoggingHandler("name", LogLevel.DEBUG, null))
				.withMessage("charset");
	}
}