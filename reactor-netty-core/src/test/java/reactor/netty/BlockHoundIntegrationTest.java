/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty;

import org.junit.jupiter.api.Test;
import reactor.blockhound.BlockingOperationError;
import reactor.netty.resources.LoopResources;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Smoke test that ensures that BlockHound is enabled.
 */
class BlockHoundIntegrationTest {

	@Test
	@SuppressWarnings("FutureReturnValueIgnored")
	void shouldDisallowBlockingCalls() {
		LoopResources resources = LoopResources.create("foo", 1, true);
		try {
			CompletableFuture<?> future = new CompletableFuture<>();
			resources.onServerSelect(false)
			         .submit(() -> {
			             try {
			                 Thread.sleep(10);
			                 future.complete(null);
			             }
			             catch (Throwable e) {
			                 future.completeExceptionally(e);
			             }
			             return "";
			         });

			assertThatExceptionOfType(ExecutionException.class)
					.isThrownBy(() -> future.get(10, TimeUnit.SECONDS))
					.withCauseInstanceOf(BlockingOperationError.class)
					.withMessageContaining("Blocking call!");
		}
		finally {
			resources.disposeLater()
			         .block(Duration.ofSeconds(10));
		}
	}
}