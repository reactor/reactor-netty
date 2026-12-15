/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.internal;

import io.netty.handler.codec.quic.Quic;

/**
 * Utility class around HTTP/3.
 * <p><strong>Note:</strong> This utility class is for internal use only. It can be removed at any time.
 *
 * @author Violeta Georgieva
 * @since 1.2.0
 */
public final class Http3 {

	/**
	 * Check if the current runtime supports HTTP/3, by verifying if {@code io.netty:netty-codec-native-quic} is on the classpath.
	 *
	 * @return true if {@code io.netty:netty-codec-native-quic} is available
	 */
	public static boolean isHttp3Available() {
		return Quic.isAvailable();
	}

	private Http3() {}
}
