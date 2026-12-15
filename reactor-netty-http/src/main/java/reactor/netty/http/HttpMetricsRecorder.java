/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http;

import reactor.netty.channel.ChannelMetricsRecorder;

import java.net.SocketAddress;

/**
 * Interface for recording metrics for HTTP protocol.
 *
 * @author Violeta Georgieva
 */
public interface HttpMetricsRecorder extends ChannelMetricsRecorder {

	/**
	 * Records the amount of the data that is received, in bytes.
	 *
	 * @param remoteAddress The remote peer
	 * @param uri the requested URI
	 * @param bytes The amount of the data that is received, in bytes
	 */
	void recordDataReceived(SocketAddress remoteAddress, String uri, long bytes);

	/**
	 * Records the amount of the data that is sent, in bytes.
	 *
	 * @param remoteAddress The remote peer
	 * @param uri the requested URI
	 * @param bytes The amount of the data that is sent, in bytes
	 */
	void recordDataSent(SocketAddress remoteAddress, String uri, long bytes);

	/**
	 * Increments the number of the errors that are occurred.
	 *
	 * @param remoteAddress The remote peer
	 * @param uri the requested URI
	 */
	void incrementErrorsCount(SocketAddress remoteAddress, String uri);
}
