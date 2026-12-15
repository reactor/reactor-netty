/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.logging;

import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpContent;
import io.netty.handler.codec.http.HttpMessage;
import io.netty.handler.codec.http.HttpRequest;
import io.netty.handler.codec.http.HttpResponse;
import io.netty.handler.codec.http.LastHttpContent;

/**
 * Representation of various {@link HttpMessage} types.
 *
 * @author Violeta Georgieva
 * @since 1.0.24
 */
public enum HttpMessageType {
	/**
	 * Represents {@link HttpRequest}.
	 * Contains information for:
	 * <ul>
	 *     <li>the decoding results</li>
	 *     <li>the request method</li>
	 *     <li>the request uri</li>
	 *     <li>the protocol version</li>
	 *     <li>the request headers</li>
	 * </ul>
	 */
	REQUEST,
	/**
	 * Represents {@link FullHttpRequest}.
	 * Contains information for:
	 * <ul>
	 *     <li>the decoding results</li>
	 *     <li>the HTTP content</li>
	 *     <li>the request method</li>
	 *     <li>the request uri</li>
	 *     <li>the protocol version</li>
	 *     <li>the request headers</li>
	 *     <li>the trailing headers</li>
	 * </ul>
	 */
	FULL_REQUEST,
	/**
	 * Represents {@link HttpResponse}.
	 * Contains information for:
	 * <ul>
	 *     <li>the decoding results</li>
	 *     <li>the protocol version</li>
	 *     <li>the response status</li>
	 *     <li>the request headers</li>
	 * </ul>
	 */
	RESPONSE,
	/**
	 * Represents {@link FullHttpResponse}.
	 * Contains information for:
	 * <ul>
	 *     <li>the decoding results</li>
	 *     <li>the HTTP content</li>
	 *     <li>the protocol version</li>
	 *     <li>the response status</li>
	 *     <li>the request headers</li>
	 *     <li>the trailing headers</li>
	 * </ul>
	 */
	FULL_RESPONSE,
	/**
	 * Represents {@link HttpContent}.
	 * Contains information for:
	 * <ul>
	 *     <li>the decoding results</li>
	 *     <li>the HTTP content</li>
	 * </ul>
	 */
	CONTENT,
	/**
	 * Represents {@link LastHttpContent}.
	 * Contains information for:
	 * <ul>
	 *     <li>the decoding results</li>
	 *     <li>the HTTP content</li>
	 *     <li>the trailing headers</li>
	 * </ul>
	 */
	LAST_CONTENT
}
