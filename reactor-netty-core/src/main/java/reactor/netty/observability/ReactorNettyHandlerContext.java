/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.observability;

import io.micrometer.core.instrument.Timer;
import org.jspecify.annotations.Nullable;

/**
 * Abstraction over all Reactor Netty contexts.
 *
 * @author Marcin Grzejszczak
 * @since 1.1.0
 */
public interface ReactorNettyHandlerContext {

	/**
	 * Obtain the timer associated to this reactor netty context.
	 * @return the current reactor netty handler context timer
	 */
	@Nullable Timer getTimer();

}
