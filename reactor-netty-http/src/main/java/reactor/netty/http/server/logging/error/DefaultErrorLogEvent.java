/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging.error;

/**
 * Provide a default implementation of an error logging event for UserEvent delivery.
 *
 * @author raccoonback
 */
final class DefaultErrorLogEvent implements ErrorLogEvent {

	private final Throwable throwable;

	DefaultErrorLogEvent(Throwable throwable) {
		this.throwable = throwable;
	}

	@Override
	public Throwable cause() {
		return throwable;
	}
}
