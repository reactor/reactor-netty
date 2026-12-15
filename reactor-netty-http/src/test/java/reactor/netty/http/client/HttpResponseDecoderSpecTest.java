/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static reactor.netty.http.HttpDecoderSpecTest.checkDefaultAllowDuplicateContentLengths;
import static reactor.netty.http.HttpDecoderSpecTest.checkDefaultInitialBufferSize;
import static reactor.netty.http.HttpDecoderSpecTest.checkDefaultMaxChunkSize;
import static reactor.netty.http.HttpDecoderSpecTest.checkDefaultMaxHeaderSize;
import static reactor.netty.http.HttpDecoderSpecTest.checkDefaultMaxInitialLineLength;
import static reactor.netty.http.HttpDecoderSpecTest.checkDefaultValidateHeaders;

/**
 * This test class verifies {@link HttpClient} response decoding.
 *
 * @author Violeta Georgieva
 */
class HttpResponseDecoderSpecTest {

	private HttpResponseDecoderSpec conf;

	@BeforeEach
	void setUp() {
		conf = new HttpResponseDecoderSpec();
	}

	@Test
	void failOnMissingResponse() {
		checkDefaultFailOnMissingResponse(conf);

		conf.failOnMissingResponse(true);

		assertThat(conf.failOnMissingResponse).as("fail on missing response").isTrue();

		checkDefaultMaxInitialLineLength(conf);
		checkDefaultMaxHeaderSize(conf);
		checkDefaultMaxChunkSize(conf);
		checkDefaultValidateHeaders(conf);
		checkDefaultInitialBufferSize(conf);
		checkDefaultAllowDuplicateContentLengths(conf);
		checkDefaultParseHttpAfterConnectRequest(conf);
		checkDefaultH2cMaxContentLength(conf);
		checkDefaultMaxDecompressionBufferSize(conf);
	}

	@Test
	void h2cMaxContentLength() {
		checkDefaultH2cMaxContentLength(conf);

		conf.h2cMaxContentLength(256);

		assertThat(conf.h2cMaxContentLength()).as("H2C max content length").isEqualTo(256);

		checkDefaultMaxInitialLineLength(conf);
		checkDefaultMaxHeaderSize(conf);
		checkDefaultMaxChunkSize(conf);
		checkDefaultValidateHeaders(conf);
		checkDefaultInitialBufferSize(conf);
		checkDefaultAllowDuplicateContentLengths(conf);
		checkDefaultFailOnMissingResponse(conf);
		checkDefaultParseHttpAfterConnectRequest(conf);
		checkDefaultMaxDecompressionBufferSize(conf);
	}

	@Test
	void parseHttpAfterConnectRequest() {
		checkDefaultParseHttpAfterConnectRequest(conf);

		conf.parseHttpAfterConnectRequest(true);

		assertThat(conf.parseHttpAfterConnectRequest).as("parse http after connect request").isTrue();

		checkDefaultMaxInitialLineLength(conf);
		checkDefaultMaxHeaderSize(conf);
		checkDefaultMaxChunkSize(conf);
		checkDefaultValidateHeaders(conf);
		checkDefaultInitialBufferSize(conf);
		checkDefaultAllowDuplicateContentLengths(conf);
		checkDefaultFailOnMissingResponse(conf);
		checkDefaultH2cMaxContentLength(conf);
		checkDefaultMaxDecompressionBufferSize(conf);
	}

	@Test
	void maxDecompressionBufferSize() {
		checkDefaultMaxDecompressionBufferSize(conf);

		conf.maxDecompressionBufferSize(10 * 1024 * 1024);

		assertThat(conf.maxDecompressionBufferSize()).as("max decompression buffer size").isEqualTo(10 * 1024 * 1024);

		checkDefaultMaxInitialLineLength(conf);
		checkDefaultMaxHeaderSize(conf);
		checkDefaultMaxChunkSize(conf);
		checkDefaultValidateHeaders(conf);
		checkDefaultInitialBufferSize(conf);
		checkDefaultAllowDuplicateContentLengths(conf);
		checkDefaultFailOnMissingResponse(conf);
		checkDefaultParseHttpAfterConnectRequest(conf);
		checkDefaultH2cMaxContentLength(conf);
	}

	@Test
	void maxDecompressionBufferSizeBadValues() {
		assertThatExceptionOfType(IllegalArgumentException.class)
				.isThrownBy(() -> conf.maxDecompressionBufferSize(-1))
				.withMessageContaining("maxDecompressionBufferSize must be positive or zero");
	}

	private static void checkDefaultFailOnMissingResponse(HttpResponseDecoderSpec conf) {
		assertThat(conf.failOnMissingResponse).as("default fail on missing response")
				.isEqualTo(HttpResponseDecoderSpec.DEFAULT_FAIL_ON_MISSING_RESPONSE)
				.isFalse();
	}

	private static void checkDefaultH2cMaxContentLength(HttpResponseDecoderSpec conf) {
		assertThat(conf.h2cMaxContentLength()).as("default H2C max content length")
				.isEqualTo(HttpResponseDecoderSpec.DEFAULT_H2C_MAX_CONTENT_LENGTH)
				.isEqualTo(65536);
	}

	private static void checkDefaultParseHttpAfterConnectRequest(HttpResponseDecoderSpec conf) {
		assertThat(conf.parseHttpAfterConnectRequest).as("default parse http after connect request")
				.isEqualTo(HttpResponseDecoderSpec.DEFAULT_PARSE_HTTP_AFTER_CONNECT_REQUEST)
				.isFalse();
	}

	private static void checkDefaultMaxDecompressionBufferSize(HttpResponseDecoderSpec conf) {
		assertThat(conf.maxDecompressionBufferSize()).as("default max decompression buffer size")
				.isEqualTo(HttpResponseDecoderSpec.DEFAULT_MAX_DECOMPRESSION_BUFFER_SIZE)
				.isZero();
	}
}
