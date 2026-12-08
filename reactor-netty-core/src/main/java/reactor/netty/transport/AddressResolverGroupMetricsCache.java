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

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;

/**
 * Weak valued cache for {@link AddressResolverGroupMetrics} wrappers.
 * <p>
 * The cache does not keep the wrapper, its {@link AddressResolverGroupMetrics#resolverGroup}
 * or its {@link AddressResolverGroupMetrics#recorder} alive. A wrapper that is still in use is
 * strongly referenced by the caller, the pool or the executor listener, so its recorder keeps
 * working; once those owners release it, the entry no longer prevents collection.
 * <p>
 * Stale entries are removed lazily during {@link #getOrCreate(int, Supplier)}, so no background
 * thread is required. The map key stays the existing integer hash; this class intentionally does
 * not change the key semantics.
 */
final class AddressResolverGroupMetricsCache<T extends AddressResolverGroupMetrics<?>> {

	private final ConcurrentMap<Integer, CacheReference<T>> cache = new ConcurrentHashMap<>();

	private final ReferenceQueue<T> queue = new ReferenceQueue<>();

	/**
	 * Returns the live wrapper for the given key, creating and installing one if needed.
	 * Concurrent callers always observe the winner, never a candidate that was not installed.
	 */
	T getOrCreate(int key, Supplier<T> factory) {
		drainQueue();

		for (;;) {
			CacheReference<T> reference = cache.get(key);
			if (reference != null) {
				T value = reference.get();
				if (value != null) {
					return value;
				}
				// Replace only the stale entry observed above; a concurrent winner must be kept.
				T candidate = factory.get();
				if (cache.replace(key, reference, new CacheReference<>(key, candidate, queue))) {
					return candidate;
				}
				continue;
			}

			T candidate = factory.get();
			CacheReference<T> newReference = new CacheReference<>(key, candidate, queue);
			CacheReference<T> winner = cache.putIfAbsent(key, newReference);
			if (winner == null) {
				return candidate;
			}
			T winnerValue = winner.get();
			if (winnerValue != null) {
				return winnerValue;
			}
			// The winner is already stale; the next iteration replaces it.
		}
	}

	private void drainQueue() {
		CacheReference<?> reference;
		while ((reference = (CacheReference<?>) queue.poll()) != null) {
			// Remove only this exact entry, never a newer value installed for the same key.
			cache.remove(reference.key, reference);
		}
	}

	static final class CacheReference<V> extends WeakReference<V> {

		final int key;

		CacheReference(int key, V referent, ReferenceQueue<V> queue) {
			super(referent, queue);
			this.key = key;
		}
	}
}
