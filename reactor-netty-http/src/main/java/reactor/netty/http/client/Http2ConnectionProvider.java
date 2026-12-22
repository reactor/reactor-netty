/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.client;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http2.Http2Connection;
import io.netty.handler.codec.http2.Http2FrameCodec;
import io.netty.handler.codec.http2.Http2StreamChannel;
import io.netty.handler.codec.http2.Http2StreamChannelBootstrap;
import io.netty.handler.ssl.ApplicationProtocolNames;
import io.netty.resolver.AddressResolverGroup;
import io.netty.util.AttributeKey;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import org.jspecify.annotations.Nullable;
import org.reactivestreams.Publisher;
import org.reactivestreams.Subscription;
import reactor.core.CoreSubscriber;
import reactor.core.Disposable;
import reactor.core.Disposables;
import reactor.core.publisher.Mono;
import reactor.core.publisher.MonoSink;
import reactor.core.publisher.Operators;
import reactor.netty.Connection;
import reactor.netty.ConnectionObserver;
import reactor.netty.channel.ChannelMetricsRecorder;
import reactor.netty.channel.ChannelOperations;
import reactor.netty.http.Http2ConnectionLiveness;
import reactor.netty.http.Http2SettingsSpec;
import reactor.netty.http.IdleTimeoutHandler;
import reactor.netty.internal.shaded.reactor.pool.PoolConfig;
import reactor.netty.internal.shaded.reactor.pool.decorators.GracefulShutdownInstrumentedPool;
import reactor.netty.resources.ConnectionPoolMetrics;
import reactor.netty.resources.ConnectionProvider;
import reactor.netty.resources.PooledConnectionProvider;
import reactor.netty.transport.ClientTransportConfig;
import reactor.netty.transport.TransportConfig;
import reactor.netty.internal.shaded.reactor.pool.InstrumentedPool;
import reactor.netty.internal.shaded.reactor.pool.PoolMetricsRecorder;
import reactor.netty.internal.shaded.reactor.pool.PooledRef;
import reactor.netty.internal.shaded.reactor.pool.PooledRefMetadata;
import reactor.util.Logger;
import reactor.util.Loggers;
import reactor.util.concurrent.Queues;
import reactor.util.context.Context;

import java.io.IOException;
import java.net.SocketAddress;
import java.time.Duration;
import java.util.Queue;
import java.util.function.BiPredicate;
import java.util.function.Function;

import static reactor.netty.ConnectionObserver.State.CONFIGURED;
import static reactor.netty.ReactorNetty.format;
import static reactor.netty.ReactorNetty.getChannelContext;
import static reactor.netty.ReactorNetty.setChannelContext;
import static reactor.netty.http.client.HttpClientState.STREAM_CONFIGURED;
import static reactor.netty.http.client.HttpClientState.UPGRADE_REJECTED;
import static reactor.netty.http.client.HttpClientState.UPGRADE_SUCCESSFUL;

/**
 * An HTTP/2 implementation for pooled {@link ConnectionProvider}.
 *
 * @author Violeta Georgieva
 * @since 1.0.0
 */
final class Http2ConnectionProvider extends PooledConnectionProvider<Connection> {
	final ConnectionProvider parent;

	Http2ConnectionProvider(ConnectionProvider parent) {
		super(initConfiguration(parent));
		this.parent = parent;
		if (parent instanceof PooledConnectionProvider) {
			((PooledConnectionProvider<?>) parent).onDispose(disposeLater());
		}
	}

	static Builder initConfiguration(ConnectionProvider parent) {
		String name = parent.name() == null ? CONNECTION_PROVIDER_NAME : CONNECTION_PROVIDER_NAME + NAME_SEPARATOR + parent.name();
		Builder builder = parent.mutate();
		if (builder != null) {
			return builder.name(name).pendingAcquireMaxCount(-1);
		}
		else {
			// this is the case when there is no pool
			// only one connection is created and used for all requests
			return ConnectionProvider.builder(name)
			                         .maxConnections(parent.maxConnections())
			                         .pendingAcquireMaxCount(-1);
		}
	}

	@Override
	@SuppressWarnings("NullAway")
	// Deliberately suppress "NullAway"
	// This method is not used with HTTP/2
	protected CoreSubscriber<PooledRef<Connection>> createDisposableAcquire(
			TransportConfig config,
			ConnectionObserver connectionObserver,
			long pendingAcquireTimeout,
			InstrumentedPool<Connection> pool,
			MonoSink<Connection> sink,
			Context currentContext) {
		return createDisposableAcquire(config, connectionObserver, pendingAcquireTimeout, pool, null, sink, currentContext);
	}

	@Override
	protected CoreSubscriber<PooledRef<Connection>> createDisposableAcquire(
			TransportConfig config,
			ConnectionObserver connectionObserver,
			long pendingAcquireTimeout,
			InstrumentedPool<Connection> pool,
			SocketAddress remoteAddress,
			MonoSink<Connection> sink,
			Context currentContext) {
		boolean acceptGzip = false;
		int maxDecompressionBufferSize = 0;
		ChannelMetricsRecorder metricsRecorder = config.metricsRecorder() != null ? config.metricsRecorder().get() : null;
		SocketAddress proxyAddress = ((ClientTransportConfig<?>) config).proxyProvider() != null ?
				((ClientTransportConfig<?>) config).proxyProvider().getProxyAddress() : null;
		Function<String, String> uriTagValue = null;
		Http2SettingsSpec http2SettingsSpec = null;
		if (config instanceof HttpClientConfig) {
			HttpClientConfig httpClientConfig = (HttpClientConfig) config;
			acceptGzip = httpClientConfig.acceptGzip;
			maxDecompressionBufferSize = httpClientConfig.decoder.maxDecompressionBufferSize();
			uriTagValue = httpClientConfig.uriTagValue;
			http2SettingsSpec = httpClientConfig.http2Settings;
		}
		return new DisposableAcquire(connectionObserver, config.channelOperationsProvider(),
				acceptGzip, maxDecompressionBufferSize, http2SettingsSpec, metricsRecorder, pendingAcquireTimeout, pool, proxyAddress, remoteAddress,
				sink, currentContext, uriTagValue);
	}

	@Override
	protected InstrumentedPool<Connection> createPool(
			TransportConfig config,
			PooledConnectionProvider.PoolFactory<Connection> poolFactory,
			SocketAddress remoteAddress,
			@Nullable AddressResolverGroup<?> resolverGroup) {
		return new PooledConnectionAllocator(parent, config, poolFactory, remoteAddress, resolverGroup).pool;
	}

	@Override
	protected InstrumentedPool<Connection> createPool(
			String id,
			TransportConfig config,
			PooledConnectionProvider.PoolFactory<Connection> poolFactory,
			SocketAddress remoteAddress,
			@Nullable AddressResolverGroup<?> resolverGroup) {
		return new PooledConnectionAllocator(parent, config, poolFactory, remoteAddress, resolverGroup,
				new MicrometerPoolMetricsRecorder(id, name(), remoteAddress)).pool;
	}

	@Override
	protected InstrumentedPool<Connection> createPool(
			String id,
			TransportConfig config,
			PooledConnectionProvider.PoolFactory<Connection> poolFactory,
			SocketAddress remoteAddress,
			@Nullable AddressResolverGroup<?> resolverGroup,
			MeterRegistrar registrar) {
		return new PooledConnectionAllocator(parent, config, poolFactory, remoteAddress, resolverGroup,
				new MeterRegistrarPoolMetricsRecorder(registrar, name(), id, remoteAddress)).pool;
	}

	@Override
	protected ConnectionPoolMetrics delegateConnectionPoolMetrics(InstrumentedPool.PoolMetrics metrics) {
		return new HttpDelegatingConnectionPoolMetrics((Http2Pool) metrics);
	}

	@Override
	protected void registerDefaultMetrics(String id, SocketAddress remoteAddress, InstrumentedPool.PoolMetrics metrics) {
		MicrometerHttp2ConnectionProviderMeterRegistrar
				.registerMetrics(name(), id, remoteAddress, metrics);
	}

	@Override
	protected void deRegisterDefaultMetrics(String id, SocketAddress remoteAddress) {
		MicrometerHttp2ConnectionProviderMeterRegistrar
				.deRegisterMetrics(name(), id, remoteAddress);
	}

	static Http2Pool.Http2PooledRef http2PooledRef(PooledRef<Connection> pooledRef) {
		return pooledRef instanceof Http2Pool.Http2PooledRef ?
				(Http2Pool.Http2PooledRef) pooledRef :
				(Http2Pool.Http2PooledRef) pooledRef.metadata();
	}

	static Http2Pool.@Nullable Slot slot(@Nullable ConnectionObserver owner) {
		if (owner instanceof DisposableAcquire) {
			return http2PooledRef(((DisposableAcquire) owner).pooledRef).slot;
		}
		if (owner instanceof SlotOwner) {
			return ((SlotOwner) owner).slot;
		}
		return null;
	}

	/**
	 * The connection is configured, the request that configured it does not own it anymore.
	 *
	 * @param channel the connection channel
	 * @param key the owner attribute key
	 * @param owner the request that configured the connection
	 * @param slot the connection slot
	 */
	static void releaseOwnership(Channel channel, AttributeKey<@Nullable ConnectionObserver> key,
			ConnectionObserver owner, Http2Pool.Slot slot) {
		if (channel.attr(key).get() == owner) {
			channel.attr(key).compareAndSet(owner, new SlotOwner(slot));
		}
	}

	static void invalidate(@Nullable ConnectionObserver owner) {
		if (owner instanceof DisposableAcquire) {
			DisposableAcquire da = (DisposableAcquire) owner;
			da.pooledRef
			  .invalidate()
			  .subscribe();
		}
	}

	static void logStreamsState(Channel channel, Http2Pool.Slot slot, String msg) {
		log.debug(format(channel, "{}, now: this connection [{} active streams and {} max active streams], " +
						"all connections [{} active streams and {} max active streams]."),
				msg,
				slot.concurrency,
				slot.maxConcurrentStreams,
				slot.pool.activeStreams(),
				slot.pool.totalMaxConcurrentStreams);
	}

	static void registerClose(Channel channel, ConnectionObserver owner) {
		channel.closeFuture()
		       .addListener(f -> {
		           if (owner instanceof DisposableAcquire) {
		               DisposableAcquire da = (DisposableAcquire) owner;
		               da.pooledRef
		                 .invalidate()
		                 .subscribe(null, null, () -> {
		                     if (log.isDebugEnabled()) {
		                         Http2Pool.Http2PooledRef http2PooledRef = http2PooledRef(da.pooledRef);
		                         logStreamsState(channel, http2PooledRef.slot, "Stream closed");
		                     }
		                 });
		           }
		       });
	}

	static final String CONNECTION_PROVIDER_NAME = "http2";
	static final String NAME_SEPARATOR = ".";

	static final Logger log = Loggers.getLogger(Http2ConnectionProvider.class);

	static final AttributeKey<@Nullable ConnectionObserver> OWNER = AttributeKey.valueOf("http2ConnectionOwner");

	/**
	 * The owner of a connection once it is configured. Only the request that configures the connection owns it,
	 * the streams have their own observers. As with a released HTTP/1.1 connection, the connection events
	 * are not propagated. It keeps only the {@link Http2Pool.Slot}, needed for updating the connection settings.
	 */
	static final class SlotOwner implements ConnectionObserver {
		final Http2Pool.Slot slot;

		SlotOwner(Http2Pool.Slot slot) {
			this.slot = slot;
		}

		@Override
		public void onStateChange(Connection connection, State newState) {
		}
	}

	static final class DelegatingConnectionObserver implements ConnectionObserver {

		@Override
		public void onUncaughtException(Connection connection, Throwable error) {
			owner(connection.channel()).onUncaughtException(connection, error);
		}

		@Override
		public void onStateChange(Connection connection, State newState) {
			owner(connection.channel()).onStateChange(connection, newState);
		}

		static ConnectionObserver owner(Channel channel) {
			ConnectionObserver obs;

			for (;;) {
				obs = channel.attr(OWNER)
				             .get();
				if (obs == null) {
					obs = new PendingConnectionObserver();
				}
				else {
					return obs;
				}
				if (channel.attr(OWNER)
				           .compareAndSet(null, obs)) {
					return obs;
				}
			}
		}
	}

	static final class DisposableAcquire
			implements CoreSubscriber<PooledRef<Connection>>, ConnectionObserver, Disposable, GenericFutureListener<Future<Http2StreamChannel>> {
		final Disposable.Composite cancellations;
		final Context currentContext;
		final ConnectionObserver obs;
		final ChannelOperations.OnSetup opsFactory;
		final boolean acceptGzip;
		final int maxDecompressionBufferSize;
		final @Nullable Http2SettingsSpec http2SettingsSpec;
		final @Nullable ChannelMetricsRecorder metricsRecorder;
		final long pendingAcquireTimeout;
		final InstrumentedPool<Connection> pool;
		final @Nullable SocketAddress proxyAddress;
		final boolean retried;
		final MonoSink<Connection> sink;
		final @Nullable Function<String, String> uriTagValue;

		@SuppressWarnings("NullAway")
		// Deliberately suppress "NullAway"
		// This is a lazy initialization
		PooledRef<Connection> pooledRef;
		@Nullable SocketAddress remoteAddress;
		// Never null when accessed - only via dispose()
		// which is registered into sink.onCancel() callback.
		// See onSubscribe(Subscription).
		@SuppressWarnings("NullAway")
		Subscription subscription;

		DisposableAcquire(
				ConnectionObserver obs,
				ChannelOperations.OnSetup opsFactory,
				boolean acceptGzip,
				int maxDecompressionBufferSize,
				@Nullable Http2SettingsSpec http2SettingsSpec,
				@Nullable ChannelMetricsRecorder metricsRecorder,
				long pendingAcquireTimeout,
				InstrumentedPool<Connection> pool,
				@Nullable SocketAddress proxyAddress,
				@Nullable SocketAddress remoteAddress,
				MonoSink<Connection> sink,
				Context currentContext,
				@Nullable Function<String, String> uriTagValue) {
			this.cancellations = Disposables.composite();
			this.currentContext = currentContext;
			this.obs = obs;
			this.opsFactory = opsFactory;
			this.acceptGzip = acceptGzip;
			this.maxDecompressionBufferSize = maxDecompressionBufferSize;
			this.http2SettingsSpec = http2SettingsSpec;
			this.metricsRecorder = metricsRecorder;
			this.pendingAcquireTimeout = pendingAcquireTimeout;
			this.pool = pool;
			this.proxyAddress = proxyAddress;
			this.remoteAddress = remoteAddress;
			this.retried = false;
			this.sink = sink;
			this.uriTagValue = uriTagValue;
		}

		DisposableAcquire(DisposableAcquire parent) {
			this.cancellations = parent.cancellations;
			this.currentContext = parent.currentContext;
			this.obs = parent.obs;
			this.opsFactory = parent.opsFactory;
			this.acceptGzip = parent.acceptGzip;
			this.maxDecompressionBufferSize = parent.maxDecompressionBufferSize;
			this.http2SettingsSpec = parent.http2SettingsSpec;
			this.metricsRecorder = parent.metricsRecorder;
			this.pendingAcquireTimeout = parent.pendingAcquireTimeout;
			this.pool = parent.pool;
			this.proxyAddress = parent.proxyAddress;
			this.remoteAddress = parent.remoteAddress;
			this.retried = true;
			this.sink = parent.sink;
			this.uriTagValue = parent.uriTagValue;
		}

		@Override
		public Context currentContext() {
			return currentContext;
		}

		@Override
		public void dispose() {
			// sink.onCancel() registration happens in onSubscribe()
			subscription.cancel();
		}

		@Override
		public void onComplete() {
			// noop
		}

		@Override
		public void onError(Throwable t) {
			sink.error(t);
		}

		@Override
		@SuppressWarnings("NullAway")
		public void onNext(PooledRef<Connection> pooledRef) {
			this.pooledRef = pooledRef;
			Channel channel = pooledRef.poolable().channel();

			if (remoteAddress == null) {
				// This can happen only if there is a custom implementation of PooledConnectionProvider.createDisposableAcquire(...),
				// with the default implementation, remoteAddress is always initialized.
				remoteAddress = channel.remoteAddress();
			}

			// Only the request that configures the connection owns it (the first one, the one that makes the H2C upgrade,
			// or the one that continues as HTTP/1.1), once the connection is configured, the streams do not own it
			ConnectionObserver current = channel.attr(OWNER).get();
			if (!(current instanceof SlotOwner)) {
				current = channel.attr(OWNER).getAndSet(this);

				if (current instanceof PendingConnectionObserver) {
					PendingConnectionObserver pending = (PendingConnectionObserver) current;
					PendingConnectionObserver.Pending p;

					while ((p = pending.pendingQueue.poll()) != null) {
						if (p.error != null) {
							onUncaughtException(p.connection, p.error);
						}
						else if (p.state != null) {
							onStateChange(p.connection, p.state);
						}
					}
					}
			}

			if (notHttp2()) {
				return;
			}

			if (isH2cUpgrade()) {
				return;
			}

			Http2Pool http2Pool = http2Pool();
			if (http2Pool.evictionPredicate != null) {
				Http2Pool.Slot slot = http2PooledRef(pooledRef).slot;
				ChannelHandlerContext frameCodec = slot.http2FrameCodecCtx();
				if (frameCodec != null) {
					IdleTimeoutHandler.addIdleTimeoutHandler(channel.pipeline(), Duration.ofMillis(http2Pool.maxIdleTime),
							new Http2ConnectionLiveness(((Http2FrameCodec) frameCodec.handler()),
									// Deliberately suppress "NullAway"
									// http2SettingsSpec != null && http2SettingsSpec.pingAckTimeout() != null in this case
									http2SettingsSpec.pingAckDropThreshold(), http2SettingsSpec.pingAckTimeout().toNanos()));
					installConnectionLivenessCheckListener(channel, slot, http2Pool);
				}
			}

			if (getChannelContext(channel) != null) {
				setChannelContext(channel, null);
			}
			// The connection is held by Http2Pool, the parent pool must not keep the request that opened it reachable
			detachOwner(channel);
			http2StreamChannelBootstrap(channel).open().addListener(this);
		}

		@Override
		@SuppressWarnings("NullAway")
		public void onStateChange(Connection connection, State newState) {
			if (newState == UPGRADE_REJECTED) {
				invalidate(connection.channel().attr(OWNER).get());
			}
			else if (newState == UPGRADE_SUCCESSFUL) {
				Http2Pool http2Pool = http2Pool();
				if (http2Pool.evictionPredicate != null) {
					Http2Pool.Slot slot = http2PooledRef(pooledRef).slot;
					ChannelHandlerContext frameCodec = slot.http2FrameCodecCtx();
					if (frameCodec != null) {
						IdleTimeoutHandler.addIdleTimeoutHandler(connection.channel().pipeline(), Duration.ofMillis(http2Pool.maxIdleTime),
								new Http2ConnectionLiveness(((Http2FrameCodec) frameCodec.handler()),
										// Deliberately suppress "NullAway"
										// http2SettingsSpec != null && http2SettingsSpec.pingAckTimeout() != null in this case
										http2SettingsSpec.pingAckDropThreshold(), http2SettingsSpec.pingAckTimeout().toNanos()));
						installConnectionLivenessCheckListener(connection.channel(), slot, http2Pool);
					}
				}
			}

			obs.onStateChange(connection, newState);

			if (newState == CONFIGURED) {
				// The request that opened the connection received the connection events, once the connection is
				// configured as HTTP/2, it must not keep this request reachable.
				// H2C upgrade waits for UPGRADE_SUCCESSFUL, HTTP/1.1 stays owned by the request.
				Http2Pool.Slot slot = http2PooledRef(pooledRef).slot;
				if (slot.http2MultiplexHandlerCtx() != null) {
					releaseOwnership(connection.channel(), OWNER, this, slot);
				}
			}
			else if (newState == UPGRADE_SUCCESSFUL) {
				// The H2C upgrade is done, the connection is configured and held by Http2Pool,
				// it must not keep this request reachable
				Channel channel = connection.channel();
				releaseOwnership(channel, OWNER, this, http2PooledRef(pooledRef).slot);
				if (getChannelContext(channel) != null) {
					setChannelContext(channel, null);
				}
				detachOwner(channel);
			}
		}

		static void installConnectionLivenessCheckListener(Channel channel, Http2Pool.Slot slot, Http2Pool http2Pool) {
			// While a PING liveness probe is in flight, the connection is excluded from acquisition;
			// re-admit it and wake any pending acquire once the probe completes.
			channel.attr(Http2ConnectionLiveness.CONNECTION_LIVENESS_CHECK_LISTENER)
			       .set(inProgress -> {
			           slot.connectionLivenessCheckInProgress = inProgress;
			           if (!inProgress) {
			               http2Pool.drain();
			           }
			       });
		}

		@Override
		public void onSubscribe(Subscription s) {
			if (Operators.validate(subscription, s)) {
				this.subscription = s;
				cancellations.add(this);
				if (!retried) {
					sink.onCancel(cancellations);
				}
				s.request(Long.MAX_VALUE);
			}
		}

		@Override
		public void onUncaughtException(Connection connection, Throwable error) {
			ConnectionObserver owner = connection.channel().attr(OWNER).get();
			if (owner instanceof DisposableAcquire) {
				Http2Pool.Http2PooledRef http2PooledRef = http2PooledRef(((DisposableAcquire) owner).pooledRef);
				if (http2PooledRef.slot.h2cUpgradeHandlerCtx() != null &&
						http2PooledRef.slot.http2MultiplexHandlerCtx() == null) {
					// Error happened before H2C upgrade
					invalidate(owner);
				}
			}

			obs.onUncaughtException(connection, error);
		}

		@Override
		@SuppressWarnings("NullAway")
		public void operationComplete(Future<Http2StreamChannel> future) {
			if (future.isSuccess()) {
				Channel channel = pooledRef.poolable().channel();
				Http2Pool.Http2PooledRef http2PooledRef = http2PooledRef(pooledRef);
				Http2Connection http2Connection = http2PooledRef.slot.http2Connection;
				Http2StreamChannel ch = future.getNow();

				if (!channel.isActive() || http2Connection == null || http2Connection.goAwayReceived()
				    || !http2Connection.local().canOpenStream()) {
					invalidate(this);
					if (!retried) {
						if (log.isDebugEnabled()) {
							log.debug(format(ch, "Immediately aborted pooled channel, max active streams is reached, " +
								"re-acquiring a new channel"));
						}
						pool.acquire(Duration.ofMillis(pendingAcquireTimeout))
						    .contextWrite(ctx -> ctx.put(CONTEXT_CALLER_EVENTLOOP, channel.eventLoop()))
						    .subscribe(new DisposableAcquire(this));
					}
					else {
						sink.error(new IOException("Error while acquiring from " + pool + ". Max active streams is reached."));
					}
				}
				else {
					Http2ConnectionProvider.registerClose(ch, this);
					if (!currentContext().isEmpty()) {
						setChannelContext(ch, currentContext());
					}
					// Deliberately suppress "NullAway"
					// remoteAddress null is handled in Http2ConnectionProvider.DisposableAcquire.onNext
					HttpClientConfig.addStreamHandlers(ch, obs.then(new HttpClientConfig.StreamConnectionObserver(currentContext())),
							opsFactory, acceptGzip, maxDecompressionBufferSize, false, metricsRecorder, proxyAddress, remoteAddress, -1, uriTagValue);

					if (log.isDebugEnabled()) {
						logStreamsState(ch, http2PooledRef.slot, "Stream opened");
					}

					ChannelOperations<?, ?> ops = ChannelOperations.get(ch);
					if (ops != null) {
						obs.onStateChange(ops, STREAM_CONFIGURED);
						sink.success(ops);
					}
				}
			}
			else {
				invalidate(this);
				sink.error(future.cause());
			}
		}

		boolean isH2cUpgrade() {
			Http2Pool.Http2PooledRef http2PooledRef = http2PooledRef(pooledRef);
			if (http2PooledRef.slot.isH2cUpgrade()) {
				ChannelOperations<?, ?> ops = ChannelOperations.get(http2PooledRef.poolable().channel());
				if (ops != null) {
					sink.success(ops);
					return true;
				}
			}
			return false;
		}

		Http2Pool http2Pool() {
			if (pool instanceof GracefulShutdownInstrumentedPool) {
				return (Http2Pool) ((GracefulShutdownInstrumentedPool<Connection>) pool).getOriginalPool();
			}
			return (Http2Pool) pool;
		}

		boolean notHttp2() {
			Channel channel = pooledRef.poolable().channel();
			Http2Pool.Http2PooledRef http2PooledRef = http2PooledRef(pooledRef);
			String applicationProtocol = http2PooledRef.slot.applicationProtocol;
			if (applicationProtocol != null) {
				if (ApplicationProtocolNames.HTTP_1_1.equals(applicationProtocol)) {
					// No information for the negotiated application-level protocol,
					// or it is HTTP/1.1, continue as an HTTP/1.1 request
					// and remove the connection from this pool.
					ChannelOperations<?, ?> ops = ChannelOperations.get(channel);
					if (ops != null) {
						sink.success(ops);
						invalidate(this);
						return true;
					}
				}
				else if (!ApplicationProtocolNames.HTTP_2.equals(applicationProtocol)) {
					channel.attr(OWNER).set(null);
					invalidate(this);
					sink.error(new IOException("Unknown protocol [" + applicationProtocol + "]."));
					return true;
				}
			}
			else if (http2PooledRef.slot.h2cUpgradeHandlerCtx() == null &&
					http2PooledRef.slot.http2MultiplexHandlerCtx() == null) {
				// It is not H2. There are no handlers for H2C upgrade/H2C prior-knowledge,
				// continue as an HTTP/1.1 request and remove the connection from this pool.
				ChannelOperations<?, ?> ops = ChannelOperations.get(channel);
				if (ops != null) {
					sink.success(ops);
					invalidate(this);
					return true;
				}
			}
			return false;
		}

		static final AttributeKey<@Nullable Http2StreamChannelBootstrap> HTTP2_STREAM_CHANNEL_BOOTSTRAP =
				AttributeKey.valueOf("http2StreamChannelBootstrap");

		static Http2StreamChannelBootstrap http2StreamChannelBootstrap(Channel channel) {
			Http2StreamChannelBootstrap http2StreamChannelBootstrap;

			for (;;) {
				http2StreamChannelBootstrap = channel.attr(HTTP2_STREAM_CHANNEL_BOOTSTRAP).get();
				if (http2StreamChannelBootstrap == null) {
					http2StreamChannelBootstrap = new Http2StreamChannelBootstrap(channel);
				}
				else {
					return http2StreamChannelBootstrap;
				}
				if (channel.attr(HTTP2_STREAM_CHANNEL_BOOTSTRAP)
						.compareAndSet(null, http2StreamChannelBootstrap)) {
					return http2StreamChannelBootstrap;
				}
			}
		}
	}

	static final class PendingConnectionObserver implements ConnectionObserver {
		final Queue<PendingConnectionObserver.Pending> pendingQueue = Queues.<PendingConnectionObserver.Pending>unbounded(4).get();

		@Override
		public void onStateChange(Connection connection, State newState) {
			pendingQueue.add(new PendingConnectionObserver.Pending(connection, null, newState));
		}

		@Override
		public void onUncaughtException(Connection connection, Throwable error) {
			pendingQueue.add(new PendingConnectionObserver.Pending(connection, error, null));
		}

		static class Pending {
			final Connection connection;
			final @Nullable Throwable error;
			final @Nullable State state;

			Pending(Connection connection, @Nullable Throwable error, @Nullable State state) {
				this.connection = connection;
				this.error = error;
				this.state = state;
			}
		}
	}

	static final class PooledConnectionAllocator {
		final ConnectionProvider parent;
		final HttpClientConfig config;
		final InstrumentedPool<Connection> pool;
		final SocketAddress remoteAddress;
		final @Nullable AddressResolverGroup<?> resolver;

		PooledConnectionAllocator(
				ConnectionProvider parent,
				TransportConfig config,
				PoolFactory<Connection> poolFactory,
				SocketAddress remoteAddress,
				@Nullable AddressResolverGroup<?> resolver) {
			this(parent, config, poolFactory, remoteAddress, resolver, null);
		}

		PooledConnectionAllocator(
				ConnectionProvider parent,
				TransportConfig config,
				PoolFactory<Connection> poolFactory,
				SocketAddress remoteAddress,
				@Nullable AddressResolverGroup<?> resolver,
				@Nullable PoolMetricsRecorder poolMetricsRecorder) {
			this.config = (HttpClientConfig) config;
			Function<PoolConfig<Connection>, InstrumentedPool<Connection>> poolConfigFunction;
			Http2SettingsSpec http2SettingsSpec = this.config.http2SettingsSpec();
			if (poolFactory.evictionPredicate() == null && poolFactory.maxIdleTime() != -1 &&
					http2SettingsSpec != null && http2SettingsSpec.pingAckTimeout() != null) {
				Http2EvictionPredicate http2EvictionPredicate = new Http2EvictionPredicate(poolFactory.maxLifeTime());
				Builder parentBuilder = parent.mutate();
				// The builder is null when the parent has no pool, e.g. ConnectionProvider.newConnection()
				this.parent = parentBuilder == null ? parent :
						parentBuilder.evictionPredicate(new Http11EvictionPredicate(poolFactory.maxIdleTime())).build();
				poolConfigFunction = poolConfig -> new Http2Pool(poolConfig, poolFactory.allocationStrategy(),
						http2EvictionPredicate, poolFactory.maxIdleTime());
			}
			else {
				this.parent = parent;
				poolConfigFunction = poolConfig -> new Http2Pool(poolConfig, poolFactory.allocationStrategy());
			}
			this.remoteAddress = remoteAddress;
			this.resolver = resolver;
			this.pool = poolMetricsRecorder == null ?
					poolFactory.newPool(connectChannel(), null, DEFAULT_DESTROY_HANDLER, DEFAULT_EVICTION_PREDICATE, poolConfigFunction) :
					poolFactory.newPool(connectChannel(), DEFAULT_DESTROY_HANDLER, DEFAULT_EVICTION_PREDICATE,
							poolMetricsRecorder, poolConfigFunction);
		}

		Publisher<Connection> connectChannel() {
			return parent.acquire(config, new DelegatingConnectionObserver(), () -> remoteAddress, resolver)
				         .map(conn -> conn);
		}

		static final BiPredicate<Connection, PooledRefMetadata> DEFAULT_EVICTION_PREDICATE =
				(connection, metadata) -> false;

		static final Function<Connection, Publisher<Void>> DEFAULT_DESTROY_HANDLER = connection -> Mono.empty();

		static final class Http11EvictionPredicate implements BiPredicate<Connection, ConnectionMetadata> {
			final long maxIdleTime;

			Http11EvictionPredicate(long maxIdleTime) {
				this.maxIdleTime = maxIdleTime;
			}

			@Override
			public boolean test(Connection connection, ConnectionMetadata meta) {
				Http2Pool.Slot slot = slot(connection.channel().attr(OWNER).get());
				boolean isNotHttp2 = slot == null || slot.http2FrameCodecCtx() == null;
				// This predicate replaces the parent provider's built-in liveness check, so it must carry
				// it: an HTTP/1.1 connection that is no longer active or persistent has to be evicted
				// regardless of idle time. HTTP/2 connections are owned by Http2Pool, hence the isNotHttp2
				// gate. See https://github.com/reactor/reactor-netty/issues/4251
				return isNotHttp2 &&
						(!connection.channel().isActive() || !connection.isPersistent() ||
								(maxIdleTime != -1 && meta.idleTime() >= maxIdleTime));
			}
		}

		static final class Http2EvictionPredicate implements BiPredicate<Connection, PooledRefMetadata> {
			final long maxLifeTime;

			Http2EvictionPredicate(long maxLifeTime) {
				this.maxLifeTime = maxLifeTime;
			}

			@Override
			public boolean test(Connection connection, PooledRefMetadata meta) {
				long effectiveMaxLifeTime = meta.maxLifeTimeMs() > 0 ? meta.maxLifeTimeMs() : maxLifeTime;
				return effectiveMaxLifeTime > 0 && meta.lifeTime() >= effectiveMaxLifeTime;
			}
		}
	}
}
