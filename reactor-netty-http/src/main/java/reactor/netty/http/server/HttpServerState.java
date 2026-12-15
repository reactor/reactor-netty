/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import reactor.netty.ConnectionObserver;

/**
 * Specific Http Server state observable by {@link HttpServer#observe(ConnectionObserver)}.
 *
 * @author Violeta Georgieva
 */
public enum HttpServerState implements ConnectionObserver.State {

	/**
	 * The request was received.
	 */
	REQUEST_RECEIVED() {
		@Override
		public String toString() {
			return "[request_received]";
		}
	},
	/**
	 * The request was received but with decoding failures.
	 */
	REQUEST_DECODING_FAILED {
		@Override
		public String toString() {
			return "[request_decoding_failed]";
		}
	}
}
