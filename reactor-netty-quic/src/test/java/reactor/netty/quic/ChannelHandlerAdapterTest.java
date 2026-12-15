/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.quic;

import org.junit.jupiter.api.Test;
import reactor.netty.ChannelHandlerAdapterAssertions;

class ChannelHandlerAdapterTest {

	@Test
	void testIsSharableOverridden() {
		ChannelHandlerAdapterAssertions.assertIsSharableOverridden("reactor.netty.quic");
	}
}
