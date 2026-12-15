/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import io.netty.handler.codec.http.HttpHeaders;
import io.netty.handler.codec.http.HttpResponseStatus;
import reactor.core.publisher.Mono;

/**
 * An HttpClient Reactive metadata contract for incoming response. It inherits several
 * accessor
 * related to HTTP
 * flow : headers, params,
 * URI, method, websocket...
 *
 * @author Stephane Maldini
 * @since 0.5
 */
public interface HttpClientResponse extends HttpClientInfos {

	/**
	 * Return response HTTP headers.
	 *
	 * @return response HTTP headers.
	 */
	HttpHeaders responseHeaders();

	/**
	 * Return the resolved HTTP Response Status.
	 *
	 * @return the resolved HTTP Response Status
	 */
	HttpResponseStatus status();

	/**
	 * Return response trailer headers.
	 *
	 * @return response trailer headers.
	 * @since 1.0.12
	 */
	Mono<HttpHeaders> trailerHeaders();
}
