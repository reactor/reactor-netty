/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging;

import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static reactor.netty.http.server.logging.AbstractAccessLogArgProvider.MISSING;

/**
 * This test class verifies {@link BaseAccessLogHandler}.
 *
 * @author limaoning
 */
class BaseAccessLogHandlerTests {

	@Test
	@SuppressWarnings("deprecation")
	void accessLog() {
		BaseAccessLogHandler handler = new BaseAccessLogHandler(null);
		assertThat(handler.accessLog).isEqualTo(BaseAccessLogHandler.DEFAULT_ACCESS_LOG);

		Function<AccessLogArgProvider, AccessLog> accessLog =
				args -> AccessLog.create("{}", args.remoteAddress());
		handler = new BaseAccessLogHandler(accessLog);
		assertThat(handler.accessLog).isEqualTo(accessLog);
	}

	@Test
	void applyAddress() {
		assertThat(BaseAccessLogHandler.applyAddress(new InetSocketAddress("127.0.0.1", 8080))).isEqualTo("127.0.0.1");
		assertThat(BaseAccessLogHandler.applyAddress(null)).isEqualTo(MISSING);
	}

}
