/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.channel;

import org.junit.jupiter.api.Test;
import reactor.netty.transport.AddressUtils;

import java.net.InetSocketAddress;
import java.util.concurrent.atomic.LongAdder;

import static org.assertj.core.api.Assertions.assertThat;

class MicrometerChannelMetricsRecorderTests {
	static final InetSocketAddress ADDRESS_1 = AddressUtils.createUnresolved("127.0.0.1", 80);
	static final InetSocketAddress ADDRESS_2 = AddressUtils.createUnresolved("0:0:0:0:0:0:0:1", 80);

	@Test
	void testGetTotalConnectionsAdder() {
		MicrometerChannelMetricsRecorder recorder = new MicrometerChannelMetricsRecorder("test", "test");

		LongAdder longAdder1 = recorder.getTotalConnectionsAdder(ADDRESS_1);

		LongAdder longAdder2 = recorder.getTotalConnectionsAdder(ADDRESS_2);

		assertThat(longAdder1).isNotSameAs(longAdder2);
	}
}
