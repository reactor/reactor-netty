/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging.error;

import reactor.util.Logger;
import reactor.util.Loggers;

import java.util.Objects;

/**
 * Log the http default error information into a Logger named {@code reactor.netty.http.server.ErrorLog} at {@code ERROR} level.
 * <p>
 * See {@link ErrorLogFactory} for convenience methods to create an error log factory to be passed to
 * {@link reactor.netty.http.server.HttpServer#errorLog(boolean, ErrorLogFactory)} during server configuration.
 *
 * @author raccoonback
 * @author Violeta Georgieva
 */
final class DefaultErrorLog implements ErrorLog {

	static final Logger LOGGER = Loggers.getLogger("reactor.netty.http.server.ErrorLog");

	final String logFormat;
	final Object[] args;

	DefaultErrorLog(String logFormat, Object... args) {
		Objects.requireNonNull(logFormat, "logFormat");
		this.logFormat = logFormat;
		this.args = args;
	}

	@Override
	public void log() {
		if (LOGGER.isErrorEnabled()) {
			LOGGER.error(logFormat, args);
		}
	}
}
