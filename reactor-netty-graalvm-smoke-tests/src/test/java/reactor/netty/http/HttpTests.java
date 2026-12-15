/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http;

import io.netty.channel.epoll.Epoll;
import io.netty.channel.kqueue.KQueue;
import io.netty.channel.uring.IoUring;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.client.HttpClient;
import reactor.netty.http.server.HttpServer;
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class HttpTests {
	@Nullable DisposableServer disposableServer;

	@AfterEach
	void tearDown() {
		if (disposableServer != null) {
			disposableServer.disposeNow();
		}
	}

	@Test
	void smokeTest() {
		String transport = System.getProperty("forceTransport");
		String osName = System.getProperty("os.name");
		if ("native".equals(transport)) {
			if ("Linux".equals(osName)) {
				assertThat(Epoll.isAvailable()).isTrue();
			}
			else if ("Mac OS X".equals(osName)) {
				assertThat(KQueue.isAvailable()).isTrue();
			}
		}
		else if ("io_uring".equals(transport) && "Linux".equals(osName)) {
			assertThat(IoUring.isAvailable()).isTrue();
		}
		else {
			assertThat(Epoll.isAvailable()).isFalse();
			assertThat(KQueue.isAvailable()).isFalse();
			assertThat(IoUring.isAvailable()).isFalse();
		}

		disposableServer =
				HttpServer.create()
				          .handle((req, res) -> res.sendString(Mono.just("Hello World!")))
				          .bindNow();

		HttpClient.create()
		          .port(disposableServer.port())
		          .get()
		          .uri("/")
		          .responseContent()
		          .aggregate()
		          .asString()
		          .as(StepVerifier::create)
		          .expectNext("Hello World!")
		          .expectComplete()
		          .verify(Duration.ofSeconds(5));
	}
}
