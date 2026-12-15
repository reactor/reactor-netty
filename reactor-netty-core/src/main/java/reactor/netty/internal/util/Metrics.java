/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.internal.util;

/**
 * Utility class around instrumentation and metrics with Micrometer.
 * <p><strong>Note:</strong> This utility class is for internal use only. It can be removed at any time.
 *
 * @author Violeta Georgieva
 * @since 1.1.0
 */
public class Metrics {

	static final boolean isMicrometerAvailable;
	static final boolean isTracingAvailable;

	static {
		boolean micrometer;
		try {
			io.micrometer.core.instrument.Metrics.globalRegistry.getRegistries();
			micrometer = true;
		}
		catch (Throwable t) {
			micrometer = false;
		}
		isMicrometerAvailable = micrometer;

		boolean tracing;
		try {
			Class.forName("io.micrometer.tracing.Tracer");
			tracing = true;
		}
		catch (Throwable t) {
			tracing = false;
		}
		isTracingAvailable = tracing;
	}

	/**
	 * Check if the current runtime supports metrics, by verifying if Micrometer Core is on the classpath.
	 *
	 * @return true if the Micrometer Core is available
	 */
	public static boolean isMicrometerAvailable() {
		return isMicrometerAvailable;
	}

	/**
	 * Check if the current runtime supports tracing, by verifying if Micrometer Tracing is on the classpath.
	 *
	 * @return true if the Micrometer Tracing is available
	 */
	public static boolean isTracingAvailable() {
		return isTracingAvailable;
	}
}