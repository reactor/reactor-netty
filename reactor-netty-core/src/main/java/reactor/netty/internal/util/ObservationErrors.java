/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.internal.util;

import io.micrometer.observation.Observation;
import org.jspecify.annotations.Nullable;
import reactor.core.Exceptions;
import reactor.util.Logger;
import reactor.util.Loggers;

import java.util.function.BiFunction;

/**
 * Utilities for configuring and recording observation errors.
 * <p><strong>Note:</strong> This utility class is for internal use only. It can be removed at any time.
 *
 * @author Violeta Georgieva
 * @since 1.4.0
 */
public final class ObservationErrors {

	/**
	 * Set the function used to map observation errors.
	 *
	 * @param observationErrorMapper the function or {@code null} to not record errors
	 * @return the previously configured function or {@code null}
	 */
	public static @Nullable BiFunction<Observation.Context, Throwable, @Nullable Throwable> observationErrorMapper(
			@Nullable BiFunction<Observation.Context, Throwable, @Nullable Throwable> observationErrorMapper) {
		BiFunction<Observation.Context, Throwable, @Nullable Throwable> previous = OBSERVATION_ERROR_MAPPER;
		OBSERVATION_ERROR_MAPPER = observationErrorMapper;
		return previous;
	}

	/**
	 * Record the failure cause when the configured function returns an error to record.
	 *
	 * @param observation the observation
	 * @param cause the failure cause
	 */
	public static void recordObservationError(Observation observation, Throwable cause) {
		BiFunction<Observation.Context, Throwable, @Nullable Throwable> mapper = OBSERVATION_ERROR_MAPPER;
		if (mapper == null || observation.isNoop()) {
			return;
		}
		try {
			Throwable error = mapper.apply(observation.getContext(), cause);
			if (error != null) {
				observation.error(error);
			}
		}
		catch (Throwable t) {
			Exceptions.throwIfFatal(t);
			log.debug("Failed to record the error for observation [" + observation.getContext().getName() + "]", t);
		}
	}

	private ObservationErrors() {
	}

	static final Logger log = Loggers.getLogger(ObservationErrors.class);

	static volatile @Nullable BiFunction<Observation.Context, Throwable, @Nullable Throwable> OBSERVATION_ERROR_MAPPER;
}
