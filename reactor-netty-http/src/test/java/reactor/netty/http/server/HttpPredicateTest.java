/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import io.netty.handler.codec.http.HttpMethod;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link HttpPredicate}.
 */
class HttpPredicateTest {

	/**
	 * {@link HttpPredicate#prefix(String)} matches {@code [prefix]/**}: the prefix itself, or the prefix followed
	 * by a segment boundary (a {@code '/'}, also percent-encoded, or the query string), but not an unrelated
	 * sibling such as {@code /filesystem-status} for {@code /files}. A prefix that already ends with {@code '/'}
	 * needs no further boundary.
	 */
	@ParameterizedTest(name = "prefix(\"{0}\") on \"{1}\" is {2}")
	@CsvSource({
			"/files,  /files,                 true",
			"/files,  /files/report.txt,      true",
			"/files,  /files?download=1,      true",
			"/files,  /files%2Freport.txt,    true",
			"/files,  /files%2freport.txt,    true",
			"/files,  /filesystem-status,     false",
			"/files,  /files-admin,           false",
			"/files/, /files/,                true",
			"/files/, /files/report.txt,      true",
			"/files/, /files,                 false",
			"/files/, /filesystem-status,     false",
			"/,       /,                      true",
			"/,       /index.html,            true",
			"/,       /files/report.txt,      true"
	})
	void prefixPredicateRespectsSegmentBoundary(String prefix, String uri, boolean expected) {
		assertThat(HttpPredicate.prefix(prefix).test(requestFor(uri))).isEqualTo(expected);
	}

	private static HttpServerRequest requestFor(String uri) {
		HttpServerRequest request = Mockito.mock(HttpServerRequest.class);
		Mockito.when(request.uri()).thenReturn(uri);
		Mockito.when(request.method()).thenReturn(HttpMethod.GET);
		return request;
	}
}
