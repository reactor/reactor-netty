/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.quic;

import io.netty.handler.codec.quic.QuicStreamChannel;
import io.netty.handler.codec.quic.QuicStreamType;

/**
 * Exposes information for the {@link QuicStreamChannel} as stream id etc.
 *
 * @author Violeta Georgieva
 */
public interface QuicStreamInfo {

	/**
	 * Returns {@code true} if the stream was created by this peer.
	 *
	 * @return {@code true} if created by this peer, {@code false} otherwise.
	 */
	boolean isLocalStream();

	/**
	 * The id of the stream.
	 *
	 * @return the stream id of this {@link QuicStreamChannel}.
	 */
	long streamId();

	/**
	 * Returns the {@link QuicStreamType} of the stream.
	 *
	 * @return {@link QuicStreamType} of this stream.
	 */
	QuicStreamType streamType();
}
