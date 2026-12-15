/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import io.netty.handler.codec.http.HttpMethod;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;

/**
 * Provides the metadata that a given handler can handle.
 * Used with the {@link HttpServerRoutes#comparator(Comparator)}.
 *
 * @author chentong
 * @since 1.0.7
 */
public interface HttpRouteHandlerMetadata {

	/**
	 * Get the http path this handler can handle.
	 *
	 * @return the http path
	 */
	@Nullable String getPath();

	/**
	 * Get the http method this handler can handle.
	 *
	 * @return the http method {@link HttpMethod}
	 * @since 1.0.11
	 */
	@Nullable HttpMethod getMethod();
}
