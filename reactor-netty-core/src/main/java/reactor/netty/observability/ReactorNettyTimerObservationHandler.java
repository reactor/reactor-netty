/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.observability;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.observation.MeterObservationHandler;
import io.micrometer.observation.Observation;

/**
 * Reactor Netty timer observation handler.
 * This timer observation handler is used to reduce memory overhead when creating Timer object instances.
 *
 * @author Pierre De Rop
 * @author Violeta Georgieva
 * @since 1.1.0
 */
public final class ReactorNettyTimerObservationHandler implements MeterObservationHandler<Observation.Context> {
	final MeterRegistry meterRegistry;

	public ReactorNettyTimerObservationHandler(MeterRegistry meterRegistry) {
		this.meterRegistry = meterRegistry;
	}

	@Override
	public void onStart(Observation.Context context) {
		Timer.Sample sample = Timer.start(meterRegistry);
		context.put(Timer.Sample.class, sample);
	}

	@Override
	public void onStop(Observation.Context context) {
		ReactorNettyHandlerContext reactorNettyContext = (ReactorNettyHandlerContext) context;
		Timer timer = reactorNettyContext.getTimer();
		if (timer != null) {
			Timer.Sample sample = context.getRequired(Timer.Sample.class);
			sample.stop(timer);
		}
	}

	@Override
	public boolean supportsContext(Observation.Context context) {
		return context instanceof ReactorNettyHandlerContext;
	}

}

