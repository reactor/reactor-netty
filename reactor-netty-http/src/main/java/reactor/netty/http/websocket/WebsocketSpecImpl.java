/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.websocket;

import org.jspecify.annotations.Nullable;

/**
 * Configurer implementation for {@link WebsocketSpec}.
 *
 * @author Dmitrii Borin
 * @author Violeta Georgieva
 * @since 0.9.5
 */
public class WebsocketSpecImpl implements WebsocketSpec {

	private final @Nullable String protocols;
	private final int maxFramePayloadLength;
	private final boolean proxyPing;
	private final boolean compress;
	private final int maxDecompressionBufferSize;

	protected WebsocketSpecImpl(WebsocketSpec.Builder<?> builder) {
		this.protocols = builder.protocols;
		this.maxFramePayloadLength = builder.maxFramePayloadLength;
		this.proxyPing = builder.handlePing;
		this.compress = builder.compress;
		this.maxDecompressionBufferSize = builder.maxDecompressionBufferSize;
	}

	@Override
	public @Nullable final String protocols() {
		return protocols;
	}

	@Override
	public final int maxFramePayloadLength() {
		return maxFramePayloadLength;
	}

	@Override
	public final boolean handlePing() {
		return proxyPing;
	}

	@Override
	public boolean compress() {
		return compress;
	}

	@Override
	public final int maxDecompressionBufferSize() {
		return maxDecompressionBufferSize;
	}
}
