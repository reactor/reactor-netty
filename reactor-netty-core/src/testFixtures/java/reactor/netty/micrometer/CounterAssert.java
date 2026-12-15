/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.micrometer;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.assertj.core.api.AbstractAssert;
import org.jspecify.annotations.Nullable;

/**
 * Assertion methods for {@link Counter}.
 * To create an instance of this class, invoke {@link CounterAssert#assertCounter(MeterRegistry, String, String...)}
 *
 * @author Violeta Georgieva
 * @since 1.0.43
 */
public final class CounterAssert extends AbstractAssert<CounterAssert, Counter> {

	public static CounterAssert assertCounter(MeterRegistry registry, String name, String... tags) {
		return new CounterAssert(registry.find(name).tags(tags).counter(), CounterAssert.class);
	}

	public CounterAssert hasCountEqualTo(double expected) {
		isNotNull();
		double count = actual.count();
		if (count != expected) {
			failWithMessage("%nExpecting count:%n  %s%nto be equal to:%n  %s", count, expected);
		}
		return this;
	}

	public CounterAssert hasCountGreaterThanOrEqualTo(double expected) {
		isNotNull();
		double count = actual.count();
		if (count < expected) {
			failWithMessage("%nExpecting count:%n  %s%nto be greater than or equal to:%n  %s", count, expected);
		}
		return this;
	}

	private CounterAssert(@Nullable Counter counter, Class<?> selfType) {
		super(counter, selfType);
	}
}
