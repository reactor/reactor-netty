/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.logging;

/**
 * Factory for generating a log message based on a given {@link HttpMessageArgProvider}.
 *
 * @author Violeta Georgieva
 * @since 1.0.4
 */
public interface HttpMessageLogFactory {

	/**
	 * Generates a log message based on a given {@link HttpMessageArgProvider} for a log with a level {@code TRACE}.
	 *
	 * @param arg the {@link HttpMessageArgProvider}
	 * @return the generated log message
	 */
	String trace(HttpMessageArgProvider arg);

	/**
	 * Generates a log message based on a given {@link HttpMessageArgProvider} for a log with a level {@code DEBUG}.
	 *
	 * @param arg the {@link HttpMessageArgProvider}
	 * @return the generated log message
	 */
	String debug(HttpMessageArgProvider arg);

	/**
	 * Generates a log message based on a given {@link HttpMessageArgProvider} for a log with a level {@code INFO}.
	 *
	 * @param arg the {@link HttpMessageArgProvider}
	 * @return the generated log message
	 */
	String info(HttpMessageArgProvider arg);

	/**
	 * Generates a log message based on a given {@link HttpMessageArgProvider} for a log with a level {@code WARN}.
	 *
	 * @param arg the {@link HttpMessageArgProvider}
	 * @return the generated log message
	 */
	String warn(HttpMessageArgProvider arg);

	/**
	 * Generates a log message based on a given {@link HttpMessageArgProvider} for a log with a level {@code ERROR}.
	 *
	 * @param arg the {@link HttpMessageArgProvider}
	 * @return the generated log message
	 */
	String error(HttpMessageArgProvider arg);
}
