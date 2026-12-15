/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * This test class verifies {@link AccessLogHandlerFactory}.
 *
 * @author limaoning
 */
class AccessLogHandlerFactoryTest {

	@Test
	void create() {
		assertThat(AccessLogHandlerFactory.H1.create(null)).isInstanceOf(AccessLogHandlerH1.class);
		assertThat(AccessLogHandlerFactory.H2.create(null)).isInstanceOf(AccessLogHandlerH2.class);
	}

}
