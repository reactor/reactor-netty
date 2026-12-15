/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import reactor.netty.http.websocket.WebsocketSpecImpl;

/**
 * Websocket server configuration.
 *
 * @author Violeta Georgieva
 * @since 0.9.5
 */
final class WebsocketServerSpecImpl extends WebsocketSpecImpl implements WebsocketServerSpec {

	@Override
	public boolean compressionAllowServerNoContext() {
		return allowServerNoContext;
	}

	@Override
	public boolean compressionPreferredClientNoContext() {
		return preferredClientNoContext;
	}

	private final boolean allowServerNoContext;
	private final boolean preferredClientNoContext;

	WebsocketServerSpecImpl(WebsocketServerSpec.Builder builder) {
		super(builder);
		this.allowServerNoContext = builder.allowServerNoContext;
		this.preferredClientNoContext = builder.preferredClientNoContext;
	}
}
