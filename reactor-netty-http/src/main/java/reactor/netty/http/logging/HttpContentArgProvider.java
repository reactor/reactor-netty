/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.logging;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.http.HttpContent;

import static reactor.netty.http.logging.HttpMessageType.CONTENT;

class HttpContentArgProvider extends AbstractHttpMessageArgProvider {

	final ByteBuf content;

	HttpContentArgProvider(HttpContent httpContent) {
		super(httpContent.decoderResult());
		this.content = httpContent.content();
	}

	@Override
	public ByteBuf content() {
		return content;
	}

	@Override
	public HttpMessageType httpMessageType() {
		return CONTENT;
	}
}
