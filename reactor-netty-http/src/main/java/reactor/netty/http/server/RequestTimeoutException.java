/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import io.netty.channel.ChannelException;

final class RequestTimeoutException extends ChannelException {
	static final String REQUEST_TIMED_OUT = "Request timed out";

	private static final long serialVersionUID = 422626851161276356L;

	RequestTimeoutException(String message) {
		super(message);
	}

	@Override
	public synchronized Throwable fillInStackTrace() {
		return this;
	}

	static RequestTimeoutException requestTimedOut() {
		return new RequestTimeoutException(REQUEST_TIMED_OUT);
	}
}
