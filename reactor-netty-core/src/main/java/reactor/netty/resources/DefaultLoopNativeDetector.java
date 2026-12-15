/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.resources;

import io.netty.channel.EventLoopGroup;
import org.jspecify.annotations.Nullable;

/**
 * Provides an {@link DefaultLoop} instance based on the available transport.
 *
 * @author Violeta Georgieva
 */
final class DefaultLoopNativeDetector {

	static final DefaultLoop INSTANCE;

	static final DefaultLoop NIO;

	@Nullable
	static final DefaultLoop IO_URING;

	@Nullable
	static final DefaultLoop EPOLL;

	@Nullable
	static final DefaultLoop KQUEUE;

	static {
		NIO = new DefaultLoopNIO();
		IO_URING = DefaultLoopIOUring.isIoUringAvailable ? new DefaultLoopIOUring() : null;
		EPOLL = DefaultLoopEpoll.isEpollAvailable ? new DefaultLoopEpoll() : null;
		KQUEUE = DefaultLoopKQueue.isKqueueAvailable ? new DefaultLoopKQueue() : null;

		if (IO_URING != null) {
			INSTANCE = IO_URING;
		}
		else if (EPOLL != null) {
			INSTANCE = EPOLL;
		}
		else if (KQUEUE != null) {
			INSTANCE = KQUEUE;
		}
		else {
			INSTANCE = NIO;
		}
	}

	/**
	 * Finds the correct {@link DefaultLoop} for the given {@link EventLoopGroup}.
	 * This method checks all available native transports to find one that supports
	 * the provided group, falling back to NIO if none match.
	 *
	 * @param group the event loop group to find a matching channel factory for
	 * @return the appropriate {@link DefaultLoop} for the group
	 */
	static DefaultLoop forGroup(EventLoopGroup group) {
		// Check each available native transport in priority order
		if (IO_URING != null && IO_URING.supportGroup(group)) {
			return IO_URING;
		}
		if (EPOLL != null && EPOLL.supportGroup(group)) {
			return EPOLL;
		}
		if (KQUEUE != null && KQUEUE.supportGroup(group)) {
			return KQUEUE;
		}
		if (NIO.supportGroup(group)) {
			return NIO;
		}

		throw new IllegalArgumentException("Unsupported event loop group: " + group);
	}
}
