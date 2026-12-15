/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.logging;

/**
 * An abstract factory for generating one and the same type of log message
 * no matter the log level that will be used.
 *
 * @author Violeta Georgieva
 * @since 1.0.24
 */
public abstract class AbstractHttpMessageLogFactory implements HttpMessageLogFactory {

	@Override
	public String trace(HttpMessageArgProvider arg) {
		return common(arg);
	}

	@Override
	public String debug(HttpMessageArgProvider arg) {
		return common(arg);
	}

	@Override
	public String info(HttpMessageArgProvider arg) {
		return common(arg);
	}

	@Override
	public String warn(HttpMessageArgProvider arg) {
		return common(arg);
	}

	@Override
	public String error(HttpMessageArgProvider arg) {
		return common(arg);
	}

	public abstract String common(HttpMessageArgProvider arg);
}
