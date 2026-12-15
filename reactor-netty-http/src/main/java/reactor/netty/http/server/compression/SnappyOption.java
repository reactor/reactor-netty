/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.compression;

import io.netty.handler.codec.compression.CompressionOptions;
import io.netty.handler.codec.compression.StandardCompressionOptions;

/**
 * Snappy compression option configuration.
 *
 * @author raccoonback
 */
final class SnappyOption implements HttpCompressionOption {

	CompressionOptions adapt() {
		return StandardCompressionOptions.snappy();
	}
}
