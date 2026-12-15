/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import io.netty.handler.codec.http.websocketx.WebSocketVersion;
import reactor.netty.http.websocket.WebsocketSpecImpl;

/**
 * Websocket client configuration.
 *
 * @author Violeta Georgieva
 * @since 0.9.7
 */
final class WebsocketClientSpecImpl extends WebsocketSpecImpl implements WebsocketClientSpec {

	@Override
	public boolean compressionAllowClientNoContext() {
		return allowClientNoContext;
	}

	@Override
	public boolean compressionRequestedServerNoContext() {
		return requestedServerNoContext;
	}

	@Override
	public WebSocketVersion version() {
		return version;
	}

	private final boolean allowClientNoContext;
	private final boolean requestedServerNoContext;
	private final WebSocketVersion version;

	WebsocketClientSpecImpl(WebsocketClientSpec.Builder builder) {
		super(builder);
		this.allowClientNoContext = builder.allowClientNoContext;
		this.requestedServerNoContext = builder.requestedServerNoContext;
		this.version = builder.version;
	}
}
