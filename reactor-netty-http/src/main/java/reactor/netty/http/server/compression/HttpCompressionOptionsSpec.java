/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.compression;

import io.netty.handler.codec.compression.Brotli;
import io.netty.handler.codec.compression.CompressionOptions;
import io.netty.handler.codec.compression.Zstd;
import io.netty.handler.codec.http.HttpContentEncoder;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * HTTP Compression configuration for the SimpleCompressionHandler.
 *
 * @author raccoonback
 * @since 1.2.3
 */
public final class HttpCompressionOptionsSpec {

	private @Nullable BrotliOption brotli;
	private DeflateOption deflate;
	private GzipOption gzip;
	private SnappyOption snappy;
	private @Nullable ZstdOption zstd;
	private int maxPipelineDepth = HttpContentEncoder.DEFAULT_MAX_PIPELINE_DEPTH;

	private HttpCompressionOptionsSpec() {
		gzip = GzipOption.provideDefault();
		deflate = DeflateOption.provideDefault();
		snappy = new SnappyOption();

		if (Brotli.isAvailable()) {
			brotli = new BrotliOption();
		}

		if (Zstd.isAvailable()) {
			zstd = ZstdOption.provideDefault();
		}
	}

	public HttpCompressionOptionsSpec(HttpCompressionOption... compressionOptions) {
		this(HttpContentEncoder.DEFAULT_MAX_PIPELINE_DEPTH, compressionOptions);
	}

	public HttpCompressionOptionsSpec(int maxPipelineDepth, HttpCompressionOption... compressionOptions) {
		this();
		if (maxPipelineDepth <= 0) {
			throw new IllegalArgumentException("maxPipelineDepth : " + maxPipelineDepth + " (expected: > 0)");
		}
		this.maxPipelineDepth = maxPipelineDepth;
		Arrays.stream(compressionOptions).forEach(this::initializeOption);
	}

	private void initializeOption(HttpCompressionOption option) {
		if (option instanceof GzipOption) {
			this.gzip = (GzipOption) option;
		}
		else if (option instanceof DeflateOption) {
			this.deflate = (DeflateOption) option;
		}
		else if (option instanceof SnappyOption) {
			this.snappy = (SnappyOption) option;
		}
		else if (Brotli.isAvailable() && option instanceof BrotliOption) {
			this.brotli = (BrotliOption) option;
		}
		else if (Zstd.isAvailable() && option instanceof ZstdOption) {
			this.zstd = (ZstdOption) option;
		}
	}

	/**
	 * Returns the maximum allowed depth of the encoding pipeline queue, the default
	 * value is set to {@link HttpContentEncoder#DEFAULT_MAX_PIPELINE_DEPTH}.
	 *
	 * @return the maximum allowed depth of the encoding pipeline queue
	 * @since 1.3.8
	 */
	public int maxPipelineDepth() {
		return this.maxPipelineDepth;
	}

	public CompressionOptions[] adapt() {
		List<CompressionOptions> options = new ArrayList<>(Arrays.asList(gzip.adapt(), deflate.adapt(), snappy.adapt()));

		if (brotli != null) {
			options.add(brotli.adapt());
		}

		if (zstd != null) {
			options.add(zstd.adapt());
		}

		return options.toArray(new CompressionOptions[0]);
	}
}
