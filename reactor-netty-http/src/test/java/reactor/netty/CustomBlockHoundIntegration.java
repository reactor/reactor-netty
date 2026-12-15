/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty;

import reactor.blockhound.BlockHound;
import reactor.blockhound.integration.BlockHoundIntegration;

public class CustomBlockHoundIntegration implements BlockHoundIntegration {

	@Override
	public void applyTo(BlockHound.Builder builder) {
		// Calls blocking SecureRandom.next
		builder.allowBlockingCallsInside("java.nio.file.TempFileHelper", "createTempFile");

		builder.allowBlockingCallsInside("reactor.core.scheduler.BoundedElasticScheduler$BoundedServices", "pick");
		builder.allowBlockingCallsInside("io.netty.handler.ssl.BouncyCastle", "isInUse");
	}
}
