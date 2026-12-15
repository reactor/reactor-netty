/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import io.micrometer.common.docs.KeyName;
import io.micrometer.observation.docs.ObservationDocumentation;

/**
 * WebSocket {@link HttpServer} observations.
 *
 * @author LivingLikeKrillin
 * @since 1.3.8
 */
enum WebSocketServerObservations implements ObservationDocumentation {

	/**
	 * WebSocket handshake metric.
	 */
	WEBSOCKET_SERVER_HANDSHAKE_TIME {
		@Override
		public KeyName[] getHighCardinalityKeyNames() {
			return HandshakeTimeHighCardinalityTags.values();
		}

		@Override
		public KeyName[] getLowCardinalityKeyNames() {
			return HandshakeTimeLowCardinalityTags.values();
		}

		@Override
		public String getName() {
			return "reactor.netty.websocket.server.handshake.time";
		}
	};

	/**
	 * Handshake Time High Cardinality Tags.
	 */
	enum HandshakeTimeHighCardinalityTags implements KeyName {

		/**
		 * Status code.
		 */
		HTTP_STATUS_CODE {
			@Override
			public String asString() {
				return "http.status_code";
			}
		},

		/**
		 * URL.
		 */
		HTTP_URL {
			@Override
			public String asString() {
				return "http.url";
			}
		},

		/**
		 * Reactor Netty type (always server).
		 */
		REACTOR_NETTY_TYPE {
			@Override
			public String asString() {
				return "reactor.netty.type";
			}
		}
	}

	/**
	 * Handshake Time Low Cardinality Tags.
	 */
	enum HandshakeTimeLowCardinalityTags implements KeyName {

		/**
		 * STATUS.
		 */
		STATUS {
			@Override
			public String asString() {
				return "status";
			}
		},

		/**
		 * URI.
		 */
		URI {
			@Override
			public String asString() {
				return "uri";
			}
		}
	}
}
