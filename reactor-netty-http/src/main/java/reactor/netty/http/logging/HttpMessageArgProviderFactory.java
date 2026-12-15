/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.logging;

import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpContent;
import io.netty.handler.codec.http.HttpRequest;
import io.netty.handler.codec.http.HttpResponse;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.handler.codec.http.LastHttpContent;
import org.jspecify.annotations.Nullable;

/**
 * Factory for creating {@link HttpContentArgProvider} based on the provided HTTP object.
 *
 * @author Violeta Georgieva
 * @since 1.0.24
 */
public final class HttpMessageArgProviderFactory {

	/**
	 * Creates {@link HttpContentArgProvider} based on the provided HTTP object.
	 *
	 * @param httpObject the HTTP object
	 * @return a new {@link HttpContentArgProvider}
	 */
	public static HttpMessageArgProvider create(Object httpObject) {
		return create(httpObject, null);
	}

	/**
	 * Creates {@link HttpContentArgProvider} based on the provided HTTP object and actual protocol version.
	 *
	 * @param httpObject the HTTP object
	 * @param actualVersion the actual HTTP version (optional, used to override the protocol version from the HTTP message)
	 * @return a new {@link HttpContentArgProvider}
	 * @since 1.2.14
	 */
	public static HttpMessageArgProvider create(Object httpObject, @Nullable HttpVersion actualVersion) {
		if (httpObject instanceof FullHttpRequest) {
			return new FullHttpRequestArgProvider((FullHttpRequest) httpObject, actualVersion);
		}
		else if (httpObject instanceof HttpRequest) {
			return new HttpRequestArgProvider((HttpRequest) httpObject, actualVersion);
		}
		else if (httpObject instanceof FullHttpResponse) {
			return new FullHttpResponseArgProvider((FullHttpResponse) httpObject, actualVersion);
		}
		else if (httpObject instanceof HttpResponse) {
			return new HttpResponseArgProvider((HttpResponse) httpObject, actualVersion);
		}
		else if (httpObject instanceof LastHttpContent) {
			return new LastHttpContentArgProvider((LastHttpContent) httpObject);
		}
		else if (httpObject instanceof HttpContent) {
			return new HttpContentArgProvider((HttpContent) httpObject);
		}
		else {
			throw new IllegalArgumentException("Unknown object: " + httpObject);
		}
	}

	private HttpMessageArgProviderFactory() {
	}
}
