/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.logging;

import io.netty.handler.codec.DecoderResult;

abstract class AbstractHttpMessageArgProvider implements HttpMessageArgProvider {

	final DecoderResult decoderResult;

	AbstractHttpMessageArgProvider(DecoderResult decoderResult) {
		this.decoderResult = decoderResult;
	}

	@Override
	public DecoderResult decoderResult() {
		return decoderResult;
	}
}
