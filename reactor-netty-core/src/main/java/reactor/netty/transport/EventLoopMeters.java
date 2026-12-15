/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.transport;

import io.micrometer.common.docs.KeyName;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.docs.MeterDocumentation;

/**
 * {@link io.netty.channel.EventLoop} meters.
 *
 * @author Violeta Georgieva
 * @since 1.1.0
 */
enum EventLoopMeters implements MeterDocumentation {

	/**
	 * Event loop pending scheduled tasks.
	 */
	PENDING_TASKS {
		@Override
		public String getName() {
			return "reactor.netty.eventloop.pending.tasks";
		}

		@Override
		public KeyName[] getKeyNames() {
			return EventLoopMetersTags.values();
		}

		@Override
		public Meter.Type getType() {
			return Meter.Type.GAUGE;
		}
	};

	enum EventLoopMetersTags implements KeyName {
		/**
		 * NAME.
		 */
		NAME {
			@Override
			public String asString() {
				return "name";
			}
		}
	}
}
