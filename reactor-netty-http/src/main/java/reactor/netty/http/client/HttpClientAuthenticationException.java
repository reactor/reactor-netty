/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

/**
 * This exception is used internally to signal that the current request requires HTTP authentication and should be retried.
 * The {@code authenticator} configured via {@link HttpClient#httpAuthentication(java.util.function.BiPredicate, java.util.function.BiConsumer)}
 * or {@link HttpClient#httpAuthenticationWhen(java.util.function.BiPredicate, java.util.function.BiFunction)}
 * will be invoked before retrying the request.
 *
 * @author raccoonback
 * @since 1.3.1
 * @see HttpClient#httpAuthentication(java.util.function.BiPredicate, java.util.function.BiConsumer)
 * @see HttpClient#httpAuthenticationWhen(java.util.function.BiPredicate, java.util.function.BiFunction)
 */
final class HttpClientAuthenticationException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	@Override
	public synchronized Throwable fillInStackTrace() {
		// omit stacktrace for this exception
		return this;
	}

	HttpClientAuthenticationException() {
		super("HTTP authentication required, triggering retry");
	}
}