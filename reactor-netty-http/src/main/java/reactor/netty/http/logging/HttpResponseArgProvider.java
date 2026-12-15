/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.logging;

import io.netty.handler.codec.http.HttpResponse;
import io.netty.handler.codec.http.HttpHeaders;
import io.netty.handler.codec.http.HttpVersion;
import org.jspecify.annotations.Nullable;

import static reactor.netty.http.logging.HttpMessageType.RESPONSE;

final class HttpResponseArgProvider extends AbstractHttpMessageArgProvider {

	final HttpHeaders httpHeaders;
	final String protocol;
	final String status;

	HttpResponseArgProvider(HttpResponse httpResponse, @Nullable HttpVersion actualVersion) {
		super(httpResponse.decoderResult());
		this.httpHeaders = httpResponse.headers();
		this.protocol = actualVersion != null ? actualVersion.text() : httpResponse.protocolVersion().text();
		this.status = httpResponse.status().toString();
	}

	@Override
	public HttpHeaders headers() {
		return httpHeaders;
	}

	@Override
	public HttpMessageType httpMessageType() {
		return RESPONSE;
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
