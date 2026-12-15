/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.logging;

import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpHeaders;
import io.netty.handler.codec.http.HttpVersion;
import org.jspecify.annotations.Nullable;

import static reactor.netty.http.logging.HttpMessageType.FULL_RESPONSE;

final class FullHttpResponseArgProvider extends LastHttpContentArgProvider {

	final HttpHeaders httpHeaders;
	final String protocol;
	final String status;

	FullHttpResponseArgProvider(FullHttpResponse fullHttpResponse, @Nullable HttpVersion actualVersion) {
		super(fullHttpResponse);
		this.httpHeaders = fullHttpResponse.headers();
		this.protocol = actualVersion != null ? actualVersion.text() : fullHttpResponse.protocolVersion().text();
		this.status = fullHttpResponse.status().toString();
	}

	@Override
	public HttpHeaders headers() {
		return httpHeaders;
	}

	@Override
	public HttpMessageType httpMessageType() {
		return FULL_RESPONSE;
	}

	@Override
	public String protocol() {
		return protocol;
	}

	@Override
	public String status() {
		return status;
	}
}
