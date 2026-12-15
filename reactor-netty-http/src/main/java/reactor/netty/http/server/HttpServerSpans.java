/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import io.micrometer.common.docs.KeyName;
import io.micrometer.tracing.docs.SpanDocumentation;

/**
 * {@link HttpServer} spans.
 *
 * @author Violeta Georgieva
 * @since 1.1.0
 */
enum HttpServerSpans implements SpanDocumentation {

	/**
	 * Response Span.
	 */
	HTTP_SERVER_RESPONSE_SPAN {
		@Override
		public String getName() {
			return "%s";
		}

		@Override
		public KeyName[] getKeyNames() {
			return ResponseTimeHighCardinalityTags.values();
		}

		@Override
		public Enum<?> overridesDefaultSpanFrom() {
			return HttpServerObservations.HTTP_SERVER_RESPONSE_TIME;
		}
	};

	enum ResponseTimeHighCardinalityTags implements KeyName {

		/**
		 * HTTP scheme.
		 */
		HTTP_SCHEME {
			@Override
			public String asString() {
				return "http.scheme";
			}
		},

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
		 * Net host name.
		 */
		NET_HOST_NAME {
			@Override
			public String asString() {
				return "net.host.name";
			}
		},

		/**
		 * Net host port.
		 */
		NET_HOST_PORT {
			@Override
			public String asString() {
				return "net.host.port";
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
}
