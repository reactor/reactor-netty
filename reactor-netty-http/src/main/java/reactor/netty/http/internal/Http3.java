/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.internal;

/**
 * Utility class around HTTP/3.
 * <p><strong>Note:</strong> This utility class is for internal use only. It can be removed at any time.
 *
 * @author Violeta Georgieva
 * @author Tobias Soloschenko
 * @since 1.2.0
 */
public final class Http3 {

	private static final boolean isHttp3Available;

	static {
		boolean http3Check = false;
		try {
			Class.forName("io.netty.handler.codec.quic.Quic");
			Class.forName("io.netty.handler.codec.http3.Http3");
			http3Check = io.netty.handler.codec.quic.Quic.isAvailable();
		}
		catch (ClassNotFoundException cnfe) {
			// noop
		}
		isHttp3Available = http3Check;
	}

	/**
	 * Check if the current runtime supports HTTP/3, by verifying if {@code io.netty:netty-codec-native-quic}
	 * and {@code io.netty:netty-codec-http3} are on the classpath.
	 *
	 * @return true if {@code io.netty:netty-codec-native-quic} and {@code io.netty:netty-codec-http3} are available
	 */
	public static boolean isHttp3Available() {
		return isHttp3Available;
	}

	private Http3() {}
}
