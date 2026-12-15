/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.internal.util;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.function.Function;

/**
 * This class contains temporary workarounds for Java 8 {@link Map} issues.
 * <p><strong>Note:</strong> This utility class is for internal use only. It can be removed at any time.
 *
 * @author zimatars
 * @since 1.0.15
 */
public final class MapUtils {

	/**
	 * This is a temporary workaround for Java 8 issue https://bugs.openjdk.org/browse/JDK-8186958. Fix is available
	 * in Java 19.
	 * <p>
	 * Calculate the initial capacity for the {@link Map} from the expected size and the default load factor
	 * for the {@link Map} (0.75).
	 *
	 * @param expectedSize the expected size
	 * @return the initial capacity for the {@link Map}
	 * @since 1.0.31
	 */
	public static int calculateInitialCapacity(int expectedSize) {
		return (int) Math.ceil(expectedSize / 0.75);
	}

	/**
	 * This is a temporary workaround for Java 8 specific performance issue https://bugs.openjdk.org/browse/JDK-8161372.
	 * Fix is available in Java 9.
	 * <p>
	 * ConcurrentHashMap.computeIfAbsent(k,v) locks when k is present.
	 * Add pre-screen before locking inside computeIfAbsent.
	 * <p><strong>Note:</strong> This utility is not for a general purpose usage.
	 * Carefully consider the removal operations from the map.
	 * If you have many remove operations that are critical, do not use this pre-screening.
	 *
	 * @param map the ConcurrentHashMap instance
	 * @param key key with which the specified value is to be associated
	 * @param mappingFunction the function to compute a value
	 * @return the current (existing or computed) value associated with
	 *         the specified key, or null if the computed value is null
	 */
	public static <K, V extends @Nullable Object> V computeIfAbsent(Map<K, @NonNull V> map, K key, Function<K, V> mappingFunction) {
		V value = map.get(key);
		return value != null ? value : map.computeIfAbsent(key, mappingFunction);
	}

	private MapUtils() {
	}
}
