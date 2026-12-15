/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import io.netty.handler.codec.http.HttpHeaders;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * This test class verifies {@link HttpServer} trailer headers handling.
 *
 * @author Violeta Georgieva
 */
class TrailerHeadersTests {

	static final String ERROR_MESSAGE_1 = "Header [%s] is not allowed as a trailer header";
	static final String ERROR_MESSAGE_2 = "Pseudo header [%s] is not allowed as a trailer header";

	static final String EMPTY = "";
	static final String HEADER_NAME_1 = "foo";
	static final String HEADER_NAME_2 = "bar";
	static final String HEADER_VALUE = "test";
	static final String PSEUDO_HEADER_NAME_1 = ":protocol";
	static final String PSEUDO_HEADER_NAME_2 = " :protocol";
	static final String PSEUDO_HEADER_NAME_3 = ":protocol ";
	static final String SPACE = " ";

	@ParameterizedTest
	@MethodSource("disallowedTrailerHeaderNames")
	void testDisallowedTrailerHeaderNames(String headerName) {
		String headerNameUpperCase = headerName.toUpperCase(Locale.ENGLISH);
		assertThatExceptionOfType(IllegalArgumentException.class)
				.isThrownBy(() -> new HttpServerOperations.TrailerHeaders(false).add(headerNameUpperCase, HEADER_VALUE))
				.withMessage(String.format(ERROR_MESSAGE_1, headerNameUpperCase));
	}

	@ParameterizedTest
	@ValueSource(strings = {EMPTY, SPACE})
	void testEmptyTrailerHeaderNames(String headerName) {
		assertThatExceptionOfType(IllegalArgumentException.class)
				.isThrownBy(() -> new HttpServerOperations.TrailerHeaders(false).add(headerName, HEADER_VALUE))
				.withMessage(String.format(ERROR_MESSAGE_1, headerName));
	}

	@ParameterizedTest
	@ValueSource(strings = {PSEUDO_HEADER_NAME_1, PSEUDO_HEADER_NAME_2, PSEUDO_HEADER_NAME_3})
	void testPseudoHeaderInTrailerHeaderNames(String headerName) {
		assertThatExceptionOfType(IllegalArgumentException.class)
				.isThrownBy(() -> new HttpServerOperations.TrailerHeaders(true).add(headerName, HEADER_VALUE))
				.withMessage(String.format(ERROR_MESSAGE_2, headerName));
	}
	@Test
	void testTrailerHeaders() {
		HttpHeaders headers = new HttpServerOperations.TrailerHeaders(false);
		assertThat(headers.isEmpty()).isTrue();
		headers.add(HEADER_NAME_1, HEADER_VALUE);
		headers.add(HEADER_NAME_2, HEADER_VALUE);
		assertThat(headers.isEmpty()).isFalse();
		assertThat(headers.size()).isEqualTo(2);
		assertThat(headers.get(HEADER_NAME_1)).isEqualTo(HEADER_VALUE);
		assertThat(headers.get(HEADER_NAME_2)).isEqualTo(HEADER_VALUE);
	}

	static Set<String> disallowedTrailerHeaderNames() {
		return HttpServerOperations.TrailerHeaders.DISALLOWED_TRAILER_HEADER_NAMES;
	}
}
