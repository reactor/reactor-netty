/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging.error;

/**
 * Define an interface to handle error log events propagated through UserEvent.
 *
 * @author raccoonback
 * @author Violeta Georgieva
 * @since 1.2.6
 */
public interface ErrorLogEvent {

	/**
	 * Creates a default {@code ErrorLogEvent} with the given throwable.
	 *
	 * @param t the throwable that occurred
	 * @return a new {@link DefaultErrorLogEvent}
	 * @see DefaultErrorLogEvent
	 */
	static ErrorLogEvent create(Throwable t) {
		return new DefaultErrorLogEvent(t);
	}

	/**
	 * Returns the throwable that occurred.
	 *
	 * @return the throwable that occurred
	 */
	Throwable cause();
}
