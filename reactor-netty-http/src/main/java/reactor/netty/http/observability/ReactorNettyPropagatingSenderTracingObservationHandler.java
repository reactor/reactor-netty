/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.observability;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.transport.SenderContext;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.handler.PropagatingSenderTracingObservationHandler;
import io.micrometer.tracing.propagation.Propagator;
import io.netty.handler.codec.http.HttpRequest;
import reactor.netty.observability.ReactorNettyHandlerContext;

/**
 * Reactor Netty specific {@link PropagatingSenderTracingObservationHandler}.
 *
 * @author Marcin Grzejszczak
 * @author Violeta Georgieva
 * @since 1.1.0
 */
public final class ReactorNettyPropagatingSenderTracingObservationHandler
		extends PropagatingSenderTracingObservationHandler<SenderContext<HttpRequest>> {

	/**
	 * Creates a new instance of {@link ReactorNettyPropagatingSenderTracingObservationHandler}.
	 *
	 * @param tracer     tracer
	 * @param propagator tracing propagator
	 */
	public ReactorNettyPropagatingSenderTracingObservationHandler(Tracer tracer, Propagator propagator) {
		super(tracer, propagator);
	}

	@Override
	public void tagSpan(SenderContext<HttpRequest> context, Span span) {
		for (KeyValue tag : context.getHighCardinalityKeyValues()) {
			span.tag(tag.getKey(), tag.getValue());
		}
	}

	@Override
	public boolean supportsContext(Observation.Context context) {
		return context instanceof ReactorNettyHandlerContext && super.supportsContext(context);
	}
}
