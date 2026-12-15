/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging.error;

import org.jspecify.annotations.Nullable;

import java.util.function.Function;
import java.util.function.Predicate;

/**
 * An interface to declare more concisely a {@link Function} that apply an {@link ErrorLog} by an
 * {@link ErrorLogArgProvider}.
 * <p>
 * Can be used in {@link reactor.netty.http.server.HttpServer#errorLog(boolean, ErrorLogFactory) errorLog} method for example.
 *
 * @author raccoonback
 * @since 1.2.6
 */
public interface ErrorLogFactory extends Function<ErrorLogArgProvider, @Nullable ErrorLog> {

	/**
	 * Helper method to create an error log factory that selectively enables error logs.
	 * <p>
	 * Any exception (represented as an {@link ErrorLogArgProvider}) that doesn't match the
	 * provided {@link Predicate} is excluded from the error log. Other exceptions are logged
	 * using the default format.
	 *
	 * @param predicate the filter that returns {@code true} if the exception should be logged, {@code false} otherwise
	 * @return an {@link ErrorLogFactory} to be used in
	 * {@link reactor.netty.http.server.HttpServer#errorLog(boolean, ErrorLogFactory)}
	 */
	static ErrorLogFactory createFilter(Predicate<ErrorLogArgProvider> predicate) {
		return input -> predicate.test(input) ? BaseErrorLogHandler.DEFAULT_ERROR_LOG.apply(input) : null;
	}

	/**
	 * Helper method to create an error log factory that selectively enables error logs and customizes
	 * the format to apply.
	 * <p>
	 * Any exception (represented as an {@link ErrorLogArgProvider}) that doesn't match the
	 * provided {@link Predicate} is excluded from the error log. Other exceptions are logged
	 * using the provided formatting {@link Function}.
	 * Create an {@link ErrorLog} instance by defining both the String format and a vararg of the relevant arguments,
	 * extracted from the {@link ErrorLogArgProvider}.
	 * <p>
	 *
	 * @param predicate the filter that returns {@code true} if the exception should be logged, {@code false} otherwise
	 * @param formatFunction the {@link ErrorLogFactory} that creates {@link ErrorLog} instances, encapsulating the
	 * format and the extraction of relevant arguments
	 * @return an {@link ErrorLogFactory} to be used in
	 * {@link reactor.netty.http.server.HttpServer#errorLog(boolean, ErrorLogFactory)}
	 */
	static ErrorLogFactory createFilter(Predicate<ErrorLogArgProvider> predicate, ErrorLogFactory formatFunction) {
		return input -> predicate.test(input) ? formatFunction.apply(input) : null;
	}

}