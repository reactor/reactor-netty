/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import java.util.Objects;

import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaders;
import io.netty.handler.codec.http.HttpResponseStatus;

/**
 * An error for signalling that an error occurred during a communication over HTTP version.
 *
 */
final class RedirectClientException extends RuntimeException {

	final String location;
	final HttpResponseStatus status;

	RedirectClientException(HttpHeaders headers, HttpResponseStatus status) {
		location = Objects.requireNonNull(headers.get(HttpHeaderNames.LOCATION), "location");
		this.status = Objects.requireNonNull(status, "status");
	}

	@Override
	public synchronized Throwable fillInStackTrace() {
		// omit stacktrace for this exception
		return this;
	}

	private static final long serialVersionUID = -8887076761196723045L;
}
