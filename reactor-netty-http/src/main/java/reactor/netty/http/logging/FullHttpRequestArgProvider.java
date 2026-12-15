/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.logging;

import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpHeaders;
import io.netty.handler.codec.http.HttpVersion;
import org.jspecify.annotations.Nullable;

import static reactor.netty.http.logging.HttpMessageType.FULL_REQUEST;

final class FullHttpRequestArgProvider extends LastHttpContentArgProvider {

	final HttpHeaders httpHeaders;
	final String method;
	final String protocol;
	final String uri;

	FullHttpRequestArgProvider(FullHttpRequest fullHttpRequest, @Nullable HttpVersion actualVersion) {
		super(fullHttpRequest);
		this.httpHeaders = fullHttpRequest.headers();
		this.method = fullHttpRequest.method().name();
		this.protocol = actualVersion != null ? actualVersion.text() : fullHttpRequest.protocolVersion().text();
		this.uri = fullHttpRequest.uri();
	}

	@Override
	public HttpHeaders headers() {
		return httpHeaders;
	}

	@Override
	public HttpMessageType httpMessageType() {
		return FULL_REQUEST;
	}

	@Override
	public String method() {
		return method;
	}

	@Override
	public String protocol() {
		return protocol;
	}

	@Override
	public String uri() {
		return uri;
	}
}
