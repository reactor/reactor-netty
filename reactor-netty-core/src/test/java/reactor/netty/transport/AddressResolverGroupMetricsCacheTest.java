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

import io.netty.resolver.AddressResolver;
import io.netty.resolver.AddressResolverGroup;
import io.netty.resolver.DefaultNameResolver;
import io.netty.util.concurrent.DefaultEventExecutor;
import io.netty.util.concurrent.EventExecutor;
import org.junit.jupiter.api.Test;
import reactor.netty.channel.ChannelMetricsRecorder;
import reactor.netty.channel.MicrometerChannelMetricsRecorder;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class AddressResolverGroupMetricsCacheTest {

	@Test
	void unusedWrapperAndRecorderCanBeCollected() throws InterruptedException {
		assertCollected(releasedReferences(false, false));
	}

	@Test
	void closedWrapperAndRecorderCanBeCollected() throws InterruptedException {
		assertCollected(releasedReferences(false, true));
	}

	@Test
	void unusedMicrometerWrapperAndRecorderCanBeCollected() throws InterruptedException {
		assertCollected(releasedReferences(true, false));
	}

	@Test
	void closedMicrometerWrapperAndRecorderCanBeCollected() throws InterruptedException {
		assertCollected(releasedReferences(true, true));
	}

	@Test
	void samePairReusesLiveWrapper() {
		TestResolverGroup group = new TestResolverGroup();
		Recorder recorder = new Recorder();
		AddressResolverGroupMetrics<?> wrapper = AddressResolverGroupMetrics.getOrCreate(group, recorder);
		try {
			assertThat(AddressResolverGroupMetrics.getOrCreate(group, recorder)).isSameAs(wrapper);
		}
		finally {
			wrapper.close();
			group.close();
		}
	}

	@Test
	void concurrentLookupsReuseLiveWrapper() throws Exception {
		TestResolverGroup group = new TestResolverGroup();
		Recorder recorder = new Recorder();
		ExecutorService executor = Executors.newFixedThreadPool(8);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<AddressResolverGroupMetrics<?>>> futures = new ArrayList<>();
		try {
			for (int i = 0; i < 32; i++) {
				futures.add(executor.submit(() -> {
					assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
					return AddressResolverGroupMetrics.getOrCreate(group, recorder);
				}));
			}
			start.countDown();
			AddressResolverGroupMetrics<?> wrapper = futures.get(0).get(5, TimeUnit.SECONDS);
			for (Future<AddressResolverGroupMetrics<?>> future : futures) {
				assertThat(future.get(5, TimeUnit.SECONDS)).isSameAs(wrapper);
			}
			wrapper.close();
		}
		finally {
			executor.shutdownNow();
			assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
			group.close();
		}
	}

	@Test
	void liveWrapperKeepsRecorderAndRecordsAfterGc() throws InterruptedException {
		AddressResolverGroupMetrics<?> wrapper = liveWrapper();
		DefaultEventExecutor executor = new DefaultEventExecutor();
		try {
			System.gc();
			Recorder recorder = (Recorder) wrapper.recorder;
			int before = recorder.resolutions.get();
			wrapper.getResolver(executor).resolve(InetSocketAddress.createUnresolved("localhost", 80))
			       .sync();
			assertThat(recorder.recorded.await(5, TimeUnit.SECONDS)).isTrue();
			assertThat(recorder.resolutions.get()).isEqualTo(before + 1);
			assertThat(AddressResolverGroupMetrics.getOrCreate(wrapper.resolverGroup, recorder)).isSameAs(wrapper);
		}
		finally {
			wrapper.close();
			wrapper.resolverGroup.close();
			executor.shutdownGracefully(0, 0, TimeUnit.MILLISECONDS).sync();
		}
	}

	@Test
	void staleEntryIsRemovedOnSubsequentLookup() throws Exception {
		AddressResolverGroupMetricsCache<AddressResolverGroupMetrics<?>> local = new AddressResolverGroupMetricsCache<>();
		TestResolverGroup groupA = new TestResolverGroup();
		Recorder recorderA = new Recorder();
		AddressResolverGroupMetrics<?> a =
				local.getOrCreate(1, () -> new AddressResolverGroupMetrics<>(groupA, recorderA));
		Map<Integer, ?> entries = entries(local);
		AddressResolverGroupMetricsCache.CacheReference<?> stale =
				(AddressResolverGroupMetricsCache.CacheReference<?>) entries.get(1);
		assertThat(stale.get()).isSameAs(a);

		// Simulate the GC notification for key A.
		stale.clear();
		stale.enqueue();

		TestResolverGroup groupB = new TestResolverGroup();
		Recorder recorderB = new Recorder();
		AddressResolverGroupMetrics<?> b =
				local.getOrCreate(2, () -> new AddressResolverGroupMetrics<>(groupB, recorderB));

		assertThat(entries.containsKey(1)).as("Drained stale entry must be removed").isFalse();
		AddressResolverGroupMetricsCache.CacheReference<?> bReference =
				(AddressResolverGroupMetricsCache.CacheReference<?>) entries.get(2);
		assertThat(bReference).isNotNull();
		assertThat(bReference.get()).isSameAs(b);
	}

	@Test
	void lateStaleNotificationDoesNotRemoveReplacement() throws Exception {
		AddressResolverGroupMetricsCache<AddressResolverGroupMetrics<?>> local = new AddressResolverGroupMetricsCache<>();
		TestResolverGroup group = new TestResolverGroup();
		Recorder recorder = new Recorder();
		AddressResolverGroupMetrics<?> first =
				local.getOrCreate(7, () -> new AddressResolverGroupMetrics<>(group, recorder));
		Map<Integer, ?> entries = entries(local);
		AddressResolverGroupMetricsCache.CacheReference<?> oldReference =
				(AddressResolverGroupMetricsCache.CacheReference<?>) entries.get(7);
		assertThat(oldReference.get()).isSameAs(first);

		// The entry becomes stale, but the notification arrives later.
		oldReference.clear();
		AddressResolverGroupMetrics<?> replacement =
				local.getOrCreate(7, () -> new AddressResolverGroupMetrics<>(group, new Recorder()));
		assertThat(replacement).isNotSameAs(first);

		oldReference.enqueue();
		AddressResolverGroupMetrics<?> third =
				local.getOrCreate(7, () -> new AddressResolverGroupMetrics<>(group, new Recorder()));

		assertThat(third).as("Late stale notification must not remove the replacement").isSameAs(replacement);
		assertThat(((AddressResolverGroupMetricsCache.CacheReference<?>) entries.get(7)).get())
				.isSameAs(replacement);
	}

	@SuppressWarnings("unchecked")
	static Map<Integer, ?> entries(AddressResolverGroupMetricsCache<?> cache) throws Exception {
		Field field = AddressResolverGroupMetricsCache.class.getDeclaredField("cache");
		field.setAccessible(true);
		return (Map<Integer, ?>) field.get(cache);
	}

	static AddressResolverGroupMetrics<?> liveWrapper() {
		return AddressResolverGroupMetrics.getOrCreate(new TestResolverGroup(), new Recorder());
	}

	static WeakReference<?>[] releasedReferences(boolean micrometer, boolean resolve) throws InterruptedException {
		TestResolverGroup group = new TestResolverGroup();
		ChannelMetricsRecorder recorder = micrometer ?
				new MicrometerChannelMetricsRecorder("cache.test", "tcp", false) : new Recorder();
		AddressResolverGroupMetrics<?> wrapper = micrometer ?
				MicrometerAddressResolverGroupMetrics.getOrCreate(group, (MicrometerChannelMetricsRecorder) recorder) :
				AddressResolverGroupMetrics.getOrCreate(group, recorder);
		WeakReference<?>[] references = {
				new WeakReference<>(wrapper), new WeakReference<>(recorder), new WeakReference<>(group)};
		DefaultEventExecutor executor = resolve ? new DefaultEventExecutor() : null;
		try {
			if (executor != null) {
				wrapper.getResolver(executor).resolve(InetSocketAddress.createUnresolved("localhost", 80)).sync();
			}
		}
		finally {
			wrapper.close();
			group.close();
			if (executor != null) {
				executor.shutdownGracefully(0, 0, TimeUnit.MILLISECONDS).sync();
			}
		}
		// Only weak references escape this method, after owned resources have terminated.
		return references;
	}

	static void assertCollected(WeakReference<?>[] references) throws InterruptedException {
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
		do {
			System.gc();
			boolean collected = true;
			for (WeakReference<?> reference : references) {
				collected &= reference.get() == null;
			}
			if (collected) {
				return;
			}
			Thread.sleep(25);
		}
		while (System.nanoTime() < deadline);
		for (WeakReference<?> reference : references) {
			assertThat(reference.get())
					.as("Static cache must not retain released resolver metrics resources")
					.isNull();
		}
	}

	static final class TestResolverGroup extends AddressResolverGroup<InetSocketAddress> {
		@Override
		protected AddressResolver<InetSocketAddress> newResolver(EventExecutor executor) {
			return new DefaultNameResolver(executor).asAddressResolver();
		}
	}

	static final class Recorder implements ChannelMetricsRecorder {
		final AtomicInteger resolutions = new AtomicInteger();
		final CountDownLatch recorded = new CountDownLatch(1);

		@Override
		public void recordDataReceived(SocketAddress address, long bytes) { }
		@Override
		public void recordDataSent(SocketAddress address, long bytes) { }
		@Override
		public void incrementErrorsCount(SocketAddress address) { }
		@Override
		public void recordTlsHandshakeTime(SocketAddress address, Duration time, String status) { }
		@Override
		public void recordConnectTime(SocketAddress address, Duration time, String status) { }
		@Override
		public void recordResolveAddressTime(SocketAddress address, Duration time, String status) {
			resolutions.incrementAndGet();
			recorded.countDown();
		}
	}
}
