/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.transport;

import io.netty.util.AttributeKey;
import org.junit.jupiter.api.Test;
import reactor.netty.DisposableServer;
import reactor.netty.tcp.TcpClient;
import reactor.netty.tcp.TcpServer;
import reactor.test.StepVerifier;

import java.net.UnknownHostException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class ClientTransportResolverHooksTest {

	private static final AttributeKey<Long> TRACE_ID_KEY = AttributeKey.newInstance("traceid");
	private static final long TRACE_ID_VALUE = 125L;

	@Test
	void shouldCallHooksInSuccessScenario() {

		final AtomicLong doOnResolve = new AtomicLong(0);
		final AtomicLong doAfterResolve = new AtomicLong(0);
		final AtomicLong doOnResolveError = new AtomicLong(0);

		final DisposableServer server = TcpServer.create().port(0).bindNow();

		TcpClient.create()
				.doOnChannelInit((connectionObserver, channel, remoteAddress) ->
					channel.attr(TRACE_ID_KEY).set(TRACE_ID_VALUE))
				.host("localhost")
				.port(server.port())
				.doOnResolve(conn -> doOnResolve.set(conn.channel().attr(TRACE_ID_KEY).get()))
				.doAfterResolve((conn, socketAddress) -> doAfterResolve.set(conn.channel().attr(TRACE_ID_KEY).get()))
				.doOnResolveError((conn, th) -> doOnResolveError.set(conn.channel().attr(TRACE_ID_KEY).get()))
				.connect()
				.block(Duration.ofSeconds(5));

		assertThat(doOnResolve).hasValue(TRACE_ID_VALUE);
		assertThat(doAfterResolve).hasValue(TRACE_ID_VALUE);
		assertThat(doOnResolveError).hasValue(0);
	}

	@Test
	void shouldCallHooksInErrorScenario() {

		final AtomicLong doOnResolve = new AtomicLong(0);
		final AtomicLong doAfterResolve = new AtomicLong(0);
		final AtomicLong doOnResolveError = new AtomicLong(0);
		final AtomicReference<Throwable> throwable = new AtomicReference<>();

		final DisposableServer server = TcpServer.create().port(0).bindNow();

		TcpClient.create()
				.doOnChannelInit((connectionObserver, channel, remoteAddress) ->
					channel.attr(TRACE_ID_KEY).set(TRACE_ID_VALUE))
				.host("idontexist")
				.port(server.port())
				.doOnResolve(conn -> doOnResolve.set(conn.channel().attr(TRACE_ID_KEY).get()))
				.doAfterResolve((conn, socket) -> doAfterResolve.set(conn.channel().attr(TRACE_ID_KEY).get()))
				.doOnResolveError((conn, th) -> {
					doOnResolveError.set(conn.channel().attr(TRACE_ID_KEY).get());
					throwable.set(th);
				})
				.connect()
				.as(StepVerifier::create)
				.expectError(UnknownHostException.class)
				.verify(Duration.ofSeconds(5));

			assertThat(doOnResolve).hasValue(TRACE_ID_VALUE);
			assertThat(doAfterResolve).hasValue(0);
			assertThat(doOnResolveError).hasValue(TRACE_ID_VALUE);
			assertThat(throwable.get()).isInstanceOf(UnknownHostException.class);
	}
}
