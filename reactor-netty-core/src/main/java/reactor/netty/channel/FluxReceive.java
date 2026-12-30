/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.channel;

import java.nio.channels.ClosedChannelException;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicReferenceFieldUpdater;
import java.util.function.IntConsumer;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufHolder;
import io.netty.channel.Channel;
import io.netty.channel.EventLoop;
import io.netty.util.ReferenceCountUtil;
import org.jspecify.annotations.Nullable;
import org.reactivestreams.Subscription;
import reactor.core.CoreSubscriber;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Operators;
import reactor.util.Logger;
import reactor.util.Loggers;

import static reactor.netty.ReactorNetty.format;

/**
 * An inbound-traffic API delegating to an underlying {@link Channel}.
 *
 * @author Stephane Maldini
 */
final class FluxReceive extends Flux<Object> implements Subscription, Disposable {

	static final int QUEUE_LOW_LIMIT = 32;

	final ChannelOperations<?, ?> parent;
	final EventLoop         eventLoop;

	@Nullable CoreSubscriber<? super Object> receiver;
	boolean                                  receiverFastpath;
	long                                     receiverDemand;
	@Nullable Queue<Object>                  receiverQueue;

	boolean needRead = true;

	volatile boolean   inboundDone;
	@Nullable Throwable inboundError;

	@SuppressWarnings("NullAway")
	// Deliberately suppress "NullAway"
	// This is a lazy initialization
	volatile IntConsumer receiverCancel;

	boolean subscribedOnce;

	// Please note, in this specific case WIP is non-volatile since all operation that
	// involves work-in-progress pattern is within Netty Event-Loops which guarantees
	// serial, thread-safe behaviour.
	// However, we need that flag in order to preserve work-in-progress guarding that
	// prevents stack overflow in case of onNext -> request -> onNext cycling on the
	// same stack
	int wip;


	FluxReceive(ChannelOperations<?, ?> parent) {

		//reset channel to manual read if re-used

		this.parent = parent;
		this.eventLoop = parent.channel().eventLoop();
		parent.channel().config()
		       .setAutoRead(false);
		CANCEL.lazySet(this, (state) -> {
			if (eventLoop.inEventLoop()) {
				if (state == 1) {
					disposeAndUnsubscribeReceiver();
				}
				else {
					unsubscribeReceiver();
				}
			}
			else {
				if (state == 1) {
					eventLoop.execute(this::disposeAndUnsubscribeReceiver);
				}
				else {
					eventLoop.execute(this::unsubscribeReceiver);
				}
			}
		});
	}

	@Override
	public void cancel() {
		doCancel(0);
	}

	final long getPending() {
		return receiverQueue != null ? receiverQueue.size() : 0;
	}

	@SuppressWarnings("ReferenceEquality")
	final boolean isCancelled() {
		return receiverCancel == CANCELLED;
	}

	@Override
	public void dispose() {
		if (inboundDone && inboundError == null && receiver != null && !receiverFastpath && getPending() > 0) {
			// The inbound completed gracefully (e.g. a WebSocket close frame) while received
			// frames still wait for demand. Disposing here (the DISCONNECTING path) must not
			// complete the receiver early and drop the queued frames: keep draining them as
			// demand arrives, the completion follows once the queue is empty. A subscriber
			// cancellation still cleans the queue.
			// See https://github.com/reactor/reactor-netty/issues/4551
			if (eventLoop.inEventLoop()) {
				drainReceiver();
			}
			else {
				eventLoop.execute(this::drainReceiver);
			}
			return;
		}
		doCancel(1);
	}

	@Override
	public boolean isDisposed() {
		return inboundDone && (receiverQueue == null || receiverQueue.isEmpty());
	}

	@Override
	public void request(long n) {
		if (Operators.validate(n)) {
			if (eventLoop.inEventLoop()) {
				this.receiverDemand = Operators.addCap(receiverDemand, n);
				drainReceiver();
			}
			else {
				eventLoop.execute(() -> {
					this.receiverDemand = Operators.addCap(receiverDemand, n);
					drainReceiver();
				});
			}
		}
	}

	@Override
	public void subscribe(CoreSubscriber<? super Object> s) {
		if (eventLoop.inEventLoop()) {
			startReceiver(s);
		}
		else {
			eventLoop.execute(() -> startReceiver(s));
		}
	}

	final void startReceiver(CoreSubscriber<? super Object> s) {
		if (!subscribedOnce) {
			subscribedOnce = true;
			if (log.isDebugEnabled()) {
				log.debug(format(parent.channel(), "{}: subscribing inbound receiver"), this);
			}
			if ((inboundDone && getPending() == 0) || isCancelled()) {
				if (inboundError != null) {
					Operators.error(s, inboundError);
					return;
				}

				Operators.complete(s);
				return;
			}

			receiver = s;

			s.onSubscribe(this);
		}
		else {
			if (inboundDone && getPending() == 0) {
				if (inboundError != null) {
					Operators.error(s, inboundError);
					return;
				}

				Operators.complete(s);
			}
			else {
				if (log.isDebugEnabled()) {
					log.debug(format(parent.channel(), "{}: Rejecting additional inbound receiver."), this);
				}

				String msg = "Rejecting additional inbound receiver. State=" + toString(false);
				IllegalStateException ex = inboundError == null ? new IllegalStateException(msg) :
						new IllegalStateException(msg, inboundError);
				Operators.error(s, ex);
			}
		}
	}

	@SuppressWarnings("ReferenceEquality")
	final void cancelReceiver(int cancelCode) {
		IntConsumer c = receiverCancel;
		if (c != CANCELLED) {
			c = CANCEL.getAndSet(this, CANCELLED);
			if (c != CANCELLED) {
				c.accept(cancelCode);
			}
		}
	}

	final void doCancel(int cancelCode) {
		cancelReceiver(cancelCode);
		if (eventLoop.inEventLoop()) {
			drainReceiver();
		}
		else {
			eventLoop.execute(this::drainReceiver);
		}
	}

	/**
	 * Releases all queued items. A failing release does not stop the cleanup,
	 * the first failure is returned and the next ones are added to it as suppressed.
	 *
	 * @param q the queue to clean
	 * @return the first release failure or {@code null}
	 */
	final @Nullable Throwable cleanQueue(@Nullable Queue<Object> q) {
		Throwable error = null;
		if (q != null) {
			Object o;
			while ((o = q.poll()) != null) {
				if (log.isDebugEnabled()) {
					log.debug(format(parent.channel(), "{}: dropping frame {}"), this, parent.asDebugLogMessage(o));
				}
				try {
					ReferenceCountUtil.release(o);
				}
				catch (Throwable t) {
					if (error == null) {
						error = t;
					}
					else {
						error.addSuppressed(t);
					}
				}
			}
		}
		return error;
	}

	@SuppressWarnings("ReferenceEquality")
	final void cleanQueueAndTerminateReceiver(@Nullable Queue<Object> q, CoreSubscriber<?> a) {
		Throwable error = cleanQueue(q);
		if (error != null) {
			Throwable ex = inboundError;
			if (ex == null) {
				inboundError = error;
			}
			else if (ex != error) {
				ex.addSuppressed(error);
			}
		}
		terminateReceiver(q, a);
	}

	@SuppressWarnings("NullAway")
	final void drainReceiver() {
		// general protect against stackoverflow onNext -> request -> onNext
		if (wip++ != 0) {
			return;
		}
		int missed = 1;
		for (;;) {
			final Queue<Object> q = receiverQueue;
			final CoreSubscriber<? super Object> a = receiver;
			boolean d = inboundDone;

			if (a == null) {
				if (isCancelled()) {
					Throwable error = cleanQueue(q);
					if (error != null) {
						parent.listener.onUncaughtException(parent, error);
					}
					return;
				}
				if (d && getPending() == 0) {
					Throwable ex = inboundError;
					if (ex != null) {
						parent.listener.onUncaughtException(parent, ex);
					}
					return;
				}
				//CHECKSTYLE:OFF
				missed = (wip -= missed);
				//CHECKSTYLE:ON
				if (missed == 0) {
					break;
				}
				continue;
			}

			long r = receiverDemand;
			long e = 0L;

			while (e != r) {
				if (isCancelled()) {
					cleanQueueAndTerminateReceiver(q, a);
					return;
				}

				d = inboundDone;
				Object v = q != null ? q.poll() : null;
				boolean empty = v == null;

				if (d && empty) {
					terminateReceiver(q, a);
					return;
				}

				if (empty) {
					break;
				}

				try {
					if (logLeakDetection.isDebugEnabled()) {
						if (v instanceof ByteBuf) {
							((ByteBuf) v).touch(format(parent.channel(), "Receiver " + a.getClass().getName() +
									" will handle the message from this point"));
						}
						else if (v instanceof ByteBufHolder) {
							((ByteBufHolder) v).touch(format(parent.channel(), "Receiver " + a.getClass().getName() +
									" will handle the message from this point"));
						}
					}
					a.onNext(v);
				}
				finally {
					try {
						ReferenceCountUtil.release(v);
					}
					catch (Throwable t) {
						inboundError = t;
						cleanQueueAndTerminateReceiver(q, a);
					}
				}

				e++;
			}

			if (isCancelled()) {
				cleanQueueAndTerminateReceiver(q, a);
				return;
			}

			if (inboundDone && (q == null || q.isEmpty())) {
				terminateReceiver(q, a);
				return;
			}

			if (r == Long.MAX_VALUE) {
				receiverFastpath = true;
				if (needRead) {
					needRead = false;
					parent.channel().config()
					       .setAutoRead(true);
				}
				//CHECKSTYLE:OFF
				missed = (wip -= missed);
				//CHECKSTYLE:ON
				if (missed == 0) {
					break;
				}
			}

			// Deliberately suppress "NullAway"
			// Deliberately not checking q == null, if e > 0L this means q != null
			if ((receiverDemand -= e) > 0L || (e > 0L && q.size() < QUEUE_LOW_LIMIT)) {
				if (needRead) {
					needRead = false;
					parent.channel().config()
					       .setAutoRead(true);
				}
			}
			else if (!needRead) {
				needRead = true;
				parent.channel().config()
				       .setAutoRead(false);
			}

			//CHECKSTYLE:OFF
			missed = (wip -= missed);
			//CHECKSTYLE:ON
			if (missed == 0) {
				break;
			}
		}
	}

	final void onInboundNext(Object msg) {
		if (inboundDone || isCancelled()) {
			if (log.isDebugEnabled()) {
				log.debug(format(parent.channel(), "{}: dropping frame {}"), this, parent.asDebugLogMessage(msg));
			}
			ReferenceCountUtil.release(msg);
			return;
		}

		if (receiverFastpath && receiver != null) {
			try {
				if (logLeakDetection.isDebugEnabled()) {
					if (msg instanceof ByteBuf) {
						((ByteBuf) msg).touch(format(parent.channel(), "Receiver " + receiver.getClass().getName() +
								" will handle the message from this point"));
					}
					else if (msg instanceof ByteBufHolder) {
						((ByteBufHolder) msg).touch(format(parent.channel(), "Receiver " + receiver.getClass().getName() +
								" will handle the message from this point"));
					}
				}
				receiver.onNext(msg);
			}
			finally {
				ReferenceCountUtil.release(msg);
			}
		}
		else {
			Queue<Object> q = receiverQueue;
			if (q == null) {
				// please note, in that case we are using non-thread safe, simple
				// ArrayDeque since all modifications on this queue happens withing
				// Netty Event Loop
				q = new ArrayDeque<>();
				receiverQueue = q;
			}
			if (logLeakDetection.isDebugEnabled()) {
				if (msg instanceof ByteBuf) {
					((ByteBuf) msg).touch(format(parent.channel(), "Buffered ByteBuf in the inbound buffer queue"));
				}
				else if (msg instanceof ByteBufHolder) {
					((ByteBufHolder) msg).touch(format(parent.channel(), "Buffered ByteBufHolder in the inbound buffer queue"));
				}
			}
			q.offer(msg);
			drainReceiver();
		}
	}

	final void onInboundComplete() {
		if (inboundDone) {
			return;
		}
		inboundDone = true;
		if (receiverFastpath) {
			CoreSubscriber<?> receiver = this.receiver;
			if (receiver != null) {
				receiver.onComplete();
			}
			return;
		}
		drainReceiver();
	}

	final void onInboundError(Throwable err) {
		if (isCancelled() || inboundDone) {
			if (log.isDebugEnabled()) {
				if (AbortedException.isConnectionReset(err)) {
					log.debug(format(parent.channel(), "Connection reset has been observed post termination"), err);
				}
				else {
					log.warn(format(parent.channel(), "An exception has been observed post termination"), err);
				}
			}
			else if (log.isWarnEnabled() && !AbortedException.isConnectionReset(err)) {
				log.warn(format(parent.channel(), "An exception has been observed post termination, use DEBUG level to see the full stack: {}"), err.toString());
			}
			return;
		}
		CoreSubscriber<?> receiver = this.receiver;
		this.inboundDone = true;
		if (parent.channel().isActive()) {
			parent.markPersistent(false);
		}

		if (err instanceof OutOfMemoryError) {
			this.inboundError = parent.wrapInboundError(err);
			try {
				if (receiver != null) {
					// propagate java.lang.OutOfMemoryError: Direct buffer memory
					receiver.onError(inboundError);
				}
			}
			finally {
				// close the connection
				// release the buffers
				parent.terminate();
			}
		}
		else if (err instanceof ClosedChannelException) {
			this.inboundError = parent.wrapInboundError(err);
		}
		else {
			this.inboundError = err;
		}

		if (receiverFastpath && receiver != null) {
			receiver.onError(inboundError);
		}
		else {
			drainReceiver();
		}
	}

	final void terminateReceiver(@Nullable Queue<?> q, CoreSubscriber<?> a) {
		if (q != null) {
			q.clear();
		}
		Throwable ex = inboundError;
		receiver = null;
		if (ex != null) {
			//parent.listener.onReceiveError(channel, ex);
			a.onError(ex);
		}
		else {
			a.onComplete();
		}
	}

	final void disposeAndUnsubscribeReceiver() {
		final CoreSubscriber<? super Object> a = receiver;
		receiverDemand = 0L;
		receiver = null;
		if (isCancelled()) {
			parent.onInboundCancel();
		}

		if (a != null) {
			Throwable ex = inboundError;
			if (ex != null) {
				a.onError(ex);
			}
			else {
				a.onComplete();
			}
		}
	}

	final void unsubscribeReceiver() {
		receiverDemand = 0L;
		receiver = null;
		if (isCancelled()) {
			parent.onInboundCancel();
		}
	}

	@Override
	public String toString() {
		return toString(true);
	}

	final String toString(boolean logErrorMessage) {
		return '[' +
				"terminated=" + inboundDone +
				", cancelled=" + isCancelled() +
				", pending=" + getPending() +
				", error=" + (logErrorMessage ? inboundError : (inboundError != null)) +
				']';
	}

	static final AtomicReferenceFieldUpdater<FluxReceive, IntConsumer> CANCEL =
			AtomicReferenceFieldUpdater.newUpdater(FluxReceive.class,
					IntConsumer.class,
					"receiverCancel");

	static final IntConsumer CANCELLED = (__) -> {
	};

	static final Logger log = Loggers.getLogger(FluxReceive.class);

	static final Logger logLeakDetection = Loggers.getLogger("_reactor.netty.channel.LeakDetection");
}
