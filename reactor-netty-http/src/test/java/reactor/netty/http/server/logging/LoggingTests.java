/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging;

import io.netty.handler.codec.http.HttpHeaderNames;

import java.nio.charset.StandardCharsets;

/**
 * Common constants for access log tests.
 *
 * @author limaoning
 */
class LoggingTests {

	static final CharSequence HEADER_CONNECTION_NAME = HttpHeaderNames.CONNECTION;
	static final String HEADER_CONNECTION_VALUE = "keep-alive";
	static final CharSequence HEADER_TEST_NAME = "test";
	static final String HEADER_TEST_VALUE = "test";
	static final String URI = "/hello";
	static final String RESPONSE_CONTENT_STRING = "Hello";
	static final byte[] RESPONSE_CONTENT = RESPONSE_CONTENT_STRING.getBytes(StandardCharsets.UTF_8);

}
