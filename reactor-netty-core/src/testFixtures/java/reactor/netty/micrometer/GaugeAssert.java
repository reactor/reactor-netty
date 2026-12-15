/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.micrometer;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.assertj.core.api.AbstractAssert;
import org.jspecify.annotations.Nullable;

/**
 * Assertion methods for {@link Gauge}.
 * To create an instance of this class, invoke {@link GaugeAssert#assertGauge(MeterRegistry, String, String...)}
 *
 * @author Violeta Georgieva
 * @since 1.0.43
 */
public final class GaugeAssert extends AbstractAssert<GaugeAssert, Gauge> {

	public static GaugeAssert assertGauge(MeterRegistry registry, String name, String... tags) {
		return new GaugeAssert(registry.find(name).tags(tags).gauge(), GaugeAssert.class);
	}

	public GaugeAssert hasValueGreaterThan(double expected) {
		isNotNull();
		double value = actual.value();
		if (value <= expected) {
			failWithMessage("%nExpecting value:%n  %s%nto be greater than:%n  %s", value, expected);
		}
		return this;
	}

	public GaugeAssert hasValueEqualTo(double expected) {
		isNotNull();
		double value = actual.value();
		if (value != expected) {
			failWithMessage("%nExpecting value:%n  %s%nto be equal to:%n  %s", value, expected);
		}
		return this;
	}

	public GaugeAssert hasValueLessThan(double expected) {
		isNotNull();
		double value = actual.value();
		if (value >= expected) {
			failWithMessage("%nExpecting value:%n  %s%n to be less than:%n  %s", value, expected);
		}
		return this;
	}

	private GaugeAssert(@Nullable Gauge gauge, Class<?> selfType) {
		super(gauge, selfType);
	}
}
