/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging.error;

/**
 * Represents a log entry for HTTP server errors.
 * Implementations of this interface define how the error information is logged.
 *
 * @author raccoonback
 * @author Violeta Georgieva
 * @since 1.2.6
 */
public interface ErrorLog {

	/**
	 * Creates a default {@code ErrorLog} with the given log format and arguments.
	 *
	 * @param logFormat the log format string
	 * @param args the list of arguments
	 * @return a new {@link DefaultErrorLog}
	 * @see DefaultErrorLog
	 */
	static ErrorLog create(String logFormat, Object... args) {
		return new DefaultErrorLog(logFormat, args);
	}

	/**
	 * Logs the error information.
	 */
	void log();
}
