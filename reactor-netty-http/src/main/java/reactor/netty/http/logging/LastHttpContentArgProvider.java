/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.logging;

import io.netty.handler.codec.http.HttpHeaders;
import io.netty.handler.codec.http.LastHttpContent;

import static reactor.netty.http.logging.HttpMessageType.LAST_CONTENT;

class LastHttpContentArgProvider extends HttpContentArgProvider {

	final HttpHeaders trailingHeaders;

	LastHttpContentArgProvider(LastHttpContent lastHttpContent) {
		super(lastHttpContent);
		this.trailingHeaders = lastHttpContent.trailingHeaders();
	}

	@Override
	public HttpMessageType httpMessageType() {
		return LAST_CONTENT;
	}

	@Override
	public HttpHeaders trailingHeaders() {
		return trailingHeaders;
	}
}
