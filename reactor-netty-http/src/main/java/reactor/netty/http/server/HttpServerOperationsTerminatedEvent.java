/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

/**
 * A user event fired through the channel pipeline during
 * {@code ChannelOperations#terminate()} via
 * {@link HttpServerOperations#afterInboundComplete() afterInboundComplete()}.
 * <p>
 * This event signals that the previous {@link HttpServerOperations} has passed
 * the channel rebind point and that keep-alive request handoff may resume.
 *
 * @since 1.2.18
 */
final class HttpServerOperationsTerminatedEvent {

	static final HttpServerOperationsTerminatedEvent INSTANCE = new HttpServerOperationsTerminatedEvent();

	private HttpServerOperationsTerminatedEvent() {
	}

	@Override
	public String toString() {
		return "HttpServerOperationsTerminatedEvent";
	}
}
