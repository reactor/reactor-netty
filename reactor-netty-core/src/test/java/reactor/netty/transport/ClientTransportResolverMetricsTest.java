/*
 * Copyright (c) 2026 VMware, Inc. or its affiliates, All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package reactor.netty.transport;

import io.netty.channel.EventLoopGroup;
import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.channel.nio.NioIoHandler;
import io.netty.resolver.AddressResolver;
import io.netty.resolver.AddressResolverGroup;
import io.netty.resolver.DefaultNameResolver;
import io.netty.util.concurrent.EventExecutor;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.netty.Connection;
import reactor.netty.DisposableServer;
import reactor.netty.channel.ChannelMetricsRecorder;
import reactor.netty.channel.MicrometerChannelMetricsRecorder;
import reactor.netty.resources.ConnectionProvider;
import reactor.netty.tcp.TcpClient;
import reactor.netty.tcp.TcpServer;

import java.lang.ref.WeakReference;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * This test class verifies the name resolution metrics of {@link ClientTransport}.
 *
 * @author Violeta Georgieva
 */
class ClientTransportResolverMetricsTest {

	@Nullable DisposableServer disposableServer;

	@BeforeEach
	void setUp() {
		disposableServer = TcpServer.create()
		                            .host("localhost")
		                            .port(0)
		                            .bindNow();
	}

	@AfterEach
	void tearDown() {
		if (disposableServer != null) {
			disposableServer.disposeNow();
		}
	}

	static Stream<Arguments> recorders() {
		return Stream.of(
				Arguments.of(Named.of("ChannelMetricsRecorder", (Supplier<ChannelMetricsRecorder>) TestChannelMetricsRecorder::new),
						AddressResolverGroupMetrics.class),
				Arguments.of(Named.of("MicrometerChannelMetricsRecorder",
						(Supplier<ChannelMetricsRecorder>) () -> new MicrometerChannelMetricsRecorder("test", "tcp")),
						MicrometerAddressResolverGroupMetrics.class));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("recorders")
	void testRecorderNotRetainedAfterNameResolution(Supplier<ChannelMetricsRecorder> recorderSupplier,
			Class<?> resolverGroupType) throws Exception {
		assertThat(disposableServer).isNotNull();
		WeakReference<ChannelMetricsRecorder> recorderRef =
				connectAndDispose(disposableServer.port(), recorderSupplier, resolverGroupType);

		for (int i = 0; i < 50 && recorderRef.get() != null; i++) {
			System.gc();
			Thread.sleep(100);
		}

		assertThat(recorderRef.get()).isNull();
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("recorders")
	void testResolverGroupsDelegateToTheSameNameResolver(Supplier<ChannelMetricsRecorder> recorderSupplier,
			Class<?> resolverGroupType) throws Exception {
		EventLoopGroup loop = new MultiThreadIoEventLoopGroup(1, NioIoHandler.newFactory());
		AddressResolverGroup<InetSocketAddress> nameResolver = new AddressResolverGroup<InetSocketAddress>() {
			@Override
			protected AddressResolver<InetSocketAddress> newResolver(EventExecutor executor) {
				return new DefaultNameResolver(executor).asAddressResolver();
			}
		};
		try {
			ChannelMetricsRecorder recorder = recorderSupplier.get();
			TcpClient client =
					TcpClient.create()
					         .resolver(nameResolver)
					         .metrics(true, () -> recorder);

			AddressResolverGroup<?> resolverGroup1 = client.configuration().resolverInternal();
			AddressResolverGroup<?> resolverGroup2 = client.configuration().resolverInternal();
			assertThat(resolverGroup1).isExactlyInstanceOf(resolverGroupType);
			assertThat(resolverGroup2).isExactlyInstanceOf(resolverGroupType);

			EventExecutor executor = loop.next();
			AddressResolver<InetSocketAddress> expected = nameResolver.getResolver(executor);
			assertThat(resolverGroup1.getResolver(executor))
					.isInstanceOfSatisfying(AddressResolverGroupMetrics.DelegatingAddressResolver.class,
							resolver -> assertThat(resolver.resolver).isSameAs(expected));
			assertThat(resolverGroup2.getResolver(executor))
					.isInstanceOfSatisfying(AddressResolverGroupMetrics.DelegatingAddressResolver.class,
							resolver -> assertThat(resolver.resolver).isSameAs(expected));
		}
		finally {
			nameResolver.close();
			loop.shutdownGracefully()
			    .get(10, TimeUnit.SECONDS);
		}
	}

	static WeakReference<ChannelMetricsRecorder> connectAndDispose(int port,
			Supplier<ChannelMetricsRecorder> recorderSupplier, Class<?> resolverGroupType) {
		ChannelMetricsRecorder recorder = recorderSupplier.get();
		TcpClient client =
				TcpClient.create(ConnectionProvider.newConnection())
				         .host("localhost")
				         .port(port)
				         .metrics(true, () -> recorder);

		assertThat(client.configuration().resolverInternal()).isExactlyInstanceOf(resolverGroupType);

		Connection connection = client.connectNow();
		connection.disposeNow();

		if (recorder instanceof TestChannelMetricsRecorder) {
			assertThat(((TestChannelMetricsRecorder) recorder).resolveAddressTimeRecorded).isTrue();
		}

		return new WeakReference<>(recorder);
	}

	static final class TestChannelMetricsRecorder implements ChannelMetricsRecorder {

		volatile boolean resolveAddressTimeRecorded;

		@Override
		public void recordDataReceived(SocketAddress remoteAddress, long bytes) {
		}

		@Override
		public void recordDataSent(SocketAddress remoteAddress, long bytes) {
		}

		@Override
		public void incrementErrorsCount(SocketAddress remoteAddress) {
		}

		@Override
		public void recordTlsHandshakeTime(SocketAddress remoteAddress, Duration time, String status) {
		}

		@Override
		public void recordConnectTime(SocketAddress remoteAddress, Duration time, String status) {
		}

		@Override
		public void recordResolveAddressTime(SocketAddress remoteAddress, Duration time, String status) {
			resolveAddressTimeRecorded = true;
		}
	}
}
