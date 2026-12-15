/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.micrometer;

import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import org.assertj.core.api.AbstractAssert;
import org.jspecify.annotations.Nullable;

/**
 * Assertion methods for {@link DistributionSummary}.
 * To create an instance of this class, invoke {@link DistributionSummaryAssert#assertDistributionSummary(MeterRegistry, String, String...)}
 *
 * @author Violeta Georgieva
 * @since 1.0.43
 */
public final class DistributionSummaryAssert extends AbstractAssert<DistributionSummaryAssert, DistributionSummary> {

	public static DistributionSummaryAssert assertDistributionSummary(MeterRegistry registry, String name, String... tags) {
		return new DistributionSummaryAssert(registry.find(name).tags(tags).summary(), DistributionSummaryAssert.class);
	}

	public DistributionSummaryAssert hasCountGreaterThanOrEqualTo(long expected) {
		isNotNull();
		long count = actual.count();
		if (count < expected) {
			failWithMessage("%nExpecting count:%n  %s%nto be greater than or equal to:%n  %s", count, expected);
		}
		return this;
	}

	public DistributionSummaryAssert hasCountEqualTo(long expected) {
		isNotNull();
		long count = actual.count();
		if (count != expected) {
			failWithMessage("%nExpecting count:%n  %s%nto be equal to:%n  %s", count, expected);
		}
		return this;
	}

	public DistributionSummaryAssert hasTotalAmountEqualTo(double expected) {
		isNotNull();
		double totalAmount = actual.totalAmount();
		if (totalAmount != expected) {
			failWithMessage("%nExpecting total amount:%n  %s%nto be equal to:%n  %s", totalAmount, expected);
		}
		return this;
	}

	public DistributionSummaryAssert hasTotalAmountGreaterThanOrEqualTo(double expected) {
		isNotNull();
		double totalAmount = actual.totalAmount();
		if (totalAmount < expected) {
			failWithMessage("%nExpecting total amount:%n  %s%nto be greater than or equal to:%n  %s", totalAmount, expected);
		}
		return this;
	}

	private DistributionSummaryAssert(@Nullable DistributionSummary distributionSummary, Class<?> selfType) {
		super(distributionSummary, selfType);
	}
}
