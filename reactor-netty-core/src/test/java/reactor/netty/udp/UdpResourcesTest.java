/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.udp;

import org.junit.jupiter.api.Test;
import reactor.netty.resources.LoopResources;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * This test class verifies {@link UdpResources}.
 *
 * @author Violeta Georgieva
 */
class UdpResourcesTest {

	@Test
	void testIssue1227() {
		UdpResources.get();

		UdpResources old = UdpResources.udpResources.get();
		assertThat(old).isNotNull();

		LoopResources loops = LoopResources.create("testIssue1227");
		UdpResources.set(loops);
		assertThat(old.isDisposed()).isTrue();

		UdpResources current = UdpResources.udpResources.get();
		assertThat(current).isNotNull();
		UdpResources.shutdownLater()
		            .block(Duration.ofSeconds(5));
		assertThat(current.isDisposed()).isTrue();
	}
}
