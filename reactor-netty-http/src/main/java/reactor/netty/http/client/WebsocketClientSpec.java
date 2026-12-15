/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import io.netty.handler.codec.http.websocketx.WebSocketVersion;
import io.netty.handler.codec.http.websocketx.extensions.compression.PerMessageDeflateClientExtensionHandshaker;
import reactor.netty.http.websocket.WebsocketSpec;

import java.util.Objects;

/**
 * Websocket client configuration.
 *
 * @author Violeta Georgieva
 * @since 0.9.7
 */
public interface WebsocketClientSpec extends WebsocketSpec {

	/**
	 * Returns whether the server is allowed to activate {@code client_no_context_takeover}.
	 *
	 * @return whether the server is allowed to activate {@code client_no_context_takeover}
	 * @since 1.1.14
	 */
	boolean compressionAllowClientNoContext();

	/**
	 * Returns whether the client needs to activate {@code server_no_context_takeover}.
	 *
	 * @return whether the client needs to activate {@code server_no_context_takeover}
	 * @since 1.1.14
	 */
	boolean compressionRequestedServerNoContext();

	/**
	 * Returns the configured WebSocket version.
	 *
	 * @return returns the configured WebSocket version
	 * @since 1.0.3
	 */
	WebSocketVersion version();

	/**
	 * Create builder with default properties.<br>
	 * version = {@link io.netty.handler.codec.http.websocketx.WebSocketVersion#V13}
	 * <br>
	 * protocols = null
	 * <br>
	 * maxFramePayloadLength = 65536
	 * <br>
	 * handlePing = false
	 * <br>
	 * compress = false
	 * <br>
	 * compressionAllowClientNoContext = false
	 * <br>
	 * compressionRequestedServerNoContext = false
	 * <br>
	 * maxDecompressionBufferSize = 0 (no limit)
	 *
	 * @return {@link Builder}
	 */
	static Builder builder() {
		return new Builder();
	}

	final class Builder extends WebsocketSpec.Builder<Builder> {

		boolean allowClientNoContext;
		boolean requestedServerNoContext;
		WebSocketVersion version = WebSocketVersion.V13;

		private Builder() {
		}

		/**
		 * Allows the server to activate {@code client_no_context_takeover}
		 * Default to false.
		 *
		 * @param allowClientNoContext allows the server to activate {@code client_no_context_takeover}
		 * @return {@literal this}
		 * @since 1.1.14
		 * @see PerMessageDeflateClientExtensionHandshaker
		 */
		public final Builder compressionAllowClientNoContext(boolean allowClientNoContext) {
			this.allowClientNoContext = allowClientNoContext;
			return this;
		}

		/**
		 * Indicates if the client needs to activate {@code server_no_context_takeover} if the server is compatible with.
		 * Default to false.
		 *
		 * @param requestedServerNoContext indicates if the client needs to activate
		 * {@code server_no_context_takeover} if the server is compatible with
		 * @return {@literal this}
		 * @since 1.1.14
		 * @see PerMessageDeflateClientExtensionHandshaker
		 */
		public final Builder compressionRequestedServerNoContext(boolean requestedServerNoContext) {
			this.requestedServerNoContext = requestedServerNoContext;
			return this;
		}

		/**
		 * Sets websocket version to use.
		 * Set to {@link io.netty.handler.codec.http.websocketx.WebSocketVersion#V13} by default
		 *
		 * @param version WebSocket version to be used
		 * @return {@literal this}
		 * @throws NullPointerException if version is null
		 * @throws IllegalArgumentException if the version is unknown
		 * @since 1.0.3
		 */
		public final Builder version(WebSocketVersion version) {
			Objects.requireNonNull(version, "version");
			if (WebSocketVersion.UNKNOWN.equals(version)) {
				throw new IllegalArgumentException("WebSocketVersion.UNKNOWN represents an invalid version, please provide a proper version");
			}
			this.version = version;
			return this;
		}

		/**
		 * Builds new {@link WebsocketClientSpec}.
		 *
		 * @return builds new {@link WebsocketClientSpec}
		 */
		public final WebsocketClientSpec build() {
			return new WebsocketClientSpecImpl(this);
		}
	}
}
