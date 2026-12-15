/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.quic;

import io.netty.handler.codec.quic.QuicStreamType;
import org.reactivestreams.Publisher;
import reactor.core.publisher.Mono;
import reactor.netty.Connection;

import java.util.function.BiFunction;

/**
 * API for creating and handling streams.
 *
 * @author Violeta Georgieva
 */
public interface QuicConnection extends Connection {

	/**
	 * Creates a bidirectional stream. A {@link Mono} completing when the stream is created,
	 * then the provided callback is invoked. If the stream creation is not
	 * successful the returned {@link Mono} fails.
	 *
	 * @param streamHandler the I/O handler for the stream
	 * @return a {@link Mono} completing when the stream is created, otherwise fails
	 */
	default Mono<Void> createStream(
			BiFunction<? super QuicInbound, ? super QuicOutbound, ? extends Publisher<Void>> streamHandler) {
		return createStream(QuicStreamType.BIDIRECTIONAL, streamHandler);
	}

	/**
	 * Creates a stream. A {@link Mono} completing when the stream is created,
	 * then the provided callback is invoked. If the stream creation is not
	 * successful the returned {@link Mono} fails.
	 *
	 * @param streamType the {@link QuicStreamType}
	 * @param streamHandler the I/O handler for the stream
	 * @return a {@link Mono} completing when the stream is created, otherwise fails
	 */
	Mono<Void> createStream(
			QuicStreamType streamType,
			BiFunction<? super QuicInbound, ? super QuicOutbound, ? extends Publisher<Void>> streamHandler);
}
