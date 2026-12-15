/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.logging;

import io.netty.handler.codec.http.HttpHeaders;
import io.netty.handler.codec.http.HttpRequest;
import io.netty.handler.codec.http.HttpVersion;
import org.jspecify.annotations.Nullable;

import static reactor.netty.http.logging.HttpMessageType.REQUEST;

final class HttpRequestArgProvider extends AbstractHttpMessageArgProvider {

	final HttpHeaders httpHeaders;
	final String method;
	final String protocol;
	final String uri;

	HttpRequestArgProvider(HttpRequest httpRequest, @Nullable HttpVersion actualVersion) {
		super(httpRequest.decoderResult());
		this.httpHeaders = httpRequest.headers();
		this.method = httpRequest.method().name();
		this.protocol = actualVersion != null ? actualVersion.text() : httpRequest.protocolVersion().text();
		this.uri = httpRequest.uri();
	}

	@Override
	public HttpHeaders headers() {
		return httpHeaders;
	}

	@Override
	public HttpMessageType httpMessageType() {
		return REQUEST;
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
