/*
 * Copyright (c) 2019-2026 VMware, Inc. or its affiliates, All Rights Reserved.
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

import io.netty.resolver.AddressResolver;
import io.netty.resolver.AddressResolverGroup;
import io.netty.util.concurrent.EventExecutor;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.Promise;
import reactor.netty.channel.ChannelMetricsRecorder;
import reactor.util.Logger;
import reactor.util.Loggers;

import java.net.SocketAddress;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

import static reactor.netty.Metrics.ERROR;
import static reactor.netty.Metrics.SUCCESS;

/**
 * Metrics related to name resolution.
 *
 * @author Violeta Georgieva
 */
class AddressResolverGroupMetrics<T extends SocketAddress> extends AddressResolverGroup<T> {

	private static final Logger log = Loggers.getLogger(AddressResolverGroupMetrics.class);

	final AddressResolverGroup<T> resolverGroup;

	final ChannelMetricsRecorder recorder;

	AddressResolverGroupMetrics(AddressResolverGroup<T> resolverGroup, ChannelMetricsRecorder recorder) {
		this.resolverGroup = resolverGroup;
		this.recorder = recorder;
	}

	/**
	 * Returns a new resolver that records metrics and delegates to the resolver of {@link #resolverGroup}.
	 * {@link #resolverGroup} already keeps one resolver per executor and closes it when the executor terminates.
	 * This group does not keep resolvers and does not add listeners to the executor, so the event loop
	 * does not hold references to this group and its {@link #recorder}.
	 *
	 * @param executor the {@link EventExecutor} which is used for the resolution
	 * @return a new resolver that records metrics
	 */
	@Override
	public AddressResolver<T> getResolver(EventExecutor executor) {
		return newResolver(executor);
	}

	@Override
	protected AddressResolver<T> newResolver(EventExecutor executor) {
		return new DelegatingAddressResolver<>(recorder, resolverGroup.getResolver(executor));
	}

	static class DelegatingAddressResolver<T extends SocketAddress> implements AddressResolver<T> {

		final ChannelMetricsRecorder recorder;
		final AddressResolver<T> resolver;

		DelegatingAddressResolver(ChannelMetricsRecorder recorder, AddressResolver<T> resolver) {
			this.recorder = recorder;
			this.resolver = resolver;
		}

		@Override
		public boolean isSupported(SocketAddress address) {
			return resolver.isSupported(address);
		}

		@Override
		public boolean isResolved(SocketAddress address) {
			return resolver.isResolved(address);
		}

		@Override
		public Future<T> resolve(SocketAddress address) {
			return resolveInternal(address, () -> resolver.resolve(address));
		}

		@Override
		public Future<T> resolve(SocketAddress address, Promise<T> promise) {
			return resolveInternal(address, () -> resolver.resolve(address, promise));
		}

		@Override
		public Future<List<T>> resolveAll(SocketAddress address) {
			return resolveAllInternal(address, () -> resolver.resolveAll(address));
		}

		@Override
		public Future<List<T>> resolveAll(SocketAddress address, Promise<List<T>> promise) {
			return resolveAllInternal(address, () -> resolver.resolveAll(address, promise));
		}

		@Override
		public void close() {
			resolver.close();
		}

		Future<T> resolveInternal(SocketAddress address, Supplier<Future<T>> resolver) {
			long resolveTimeStart = System.nanoTime();
			return resolver.get()
			               .addListener(
			                   future -> record(resolveTimeStart,
			                                    future.isSuccess() ? SUCCESS : ERROR,
			                                    address));
		}

		Future<List<T>> resolveAllInternal(SocketAddress address, Supplier<Future<List<T>>> resolver) {
			long resolveTimeStart = System.nanoTime();
			return resolver.get()
			               .addListener(
			                   future -> record(resolveTimeStart,
			                                    future.isSuccess() ? SUCCESS : ERROR,
			                                    address));
		}

		void record(long resolveTimeStart, String status, SocketAddress remoteAddress) {
			try {
				recorder.recordResolveAddressTime(
						remoteAddress,
						Duration.ofNanos(System.nanoTime() - resolveTimeStart),
						status);
			}
			catch (RuntimeException e) {
				if (log.isWarnEnabled()) {
					log.warn("Exception caught while recording metrics.", e);
				}
				// Allow request-response exchange to continue, unaffected by metrics problem
			}
		}
	}
}
