/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.resources;

import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import reactor.core.Disposable;
import reactor.pool.PoolMetricsRecorder;

import java.net.SocketAddress;
import java.util.concurrent.TimeUnit;

import static reactor.netty.Metrics.ERROR;
import static reactor.netty.Metrics.REGISTRY;
import static reactor.netty.Metrics.SUCCESS;
import static reactor.netty.Metrics.formatSocketAddress;
import static reactor.netty.resources.ConnectionProviderMeters.CONNECTIONS_LIFETIME;
import static reactor.netty.resources.ConnectionProviderMeters.PENDING_CONNECTIONS_TIME;
import static reactor.netty.resources.ConnectionProviderMeters.PendingConnectionsTimeTags.ID;
import static reactor.netty.resources.ConnectionProviderMeters.PendingConnectionsTimeTags.NAME;
import static reactor.netty.resources.ConnectionProviderMeters.PendingConnectionsTimeTags.REMOTE_ADDRESS;
import static reactor.netty.resources.ConnectionProviderMeters.PendingConnectionsTimeTags.STATUS;

final class MicrometerPoolMetricsRecorder implements Disposable, PoolMetricsRecorder {

	final Timer connectionsLifetime;
	final Timer pendingSuccessTimer;
	final Timer pendingErrorTimer;

	MicrometerPoolMetricsRecorder(String id, String poolName, SocketAddress remoteAddress) {
		connectionsLifetime = buildTimer(id, poolName, remoteAddress);
		pendingSuccessTimer = buildTimer(id, poolName, remoteAddress, SUCCESS);
		pendingErrorTimer = buildTimer(id, poolName, remoteAddress, ERROR);
	}

	@Override
	public void recordAllocationSuccessAndLatency(long latencyMs) {
		//noop
	}

	@Override
	public void recordAllocationFailureAndLatency(long latencyMs) {
		//noop
	}

	@Override
	public void recordResetLatency(long latencyMs) {
		//noop
	}

	@Override
	public void recordDestroyLatency(long latencyMs) {
		//noop
	}

	@Override
	public void recordRecycled() {
		//noop
	}

	@Override
	public void recordLifetimeDuration(long millisecondsSinceAllocation) {
		connectionsLifetime.record(millisecondsSinceAllocation, TimeUnit.MILLISECONDS);
	}

	@Override
	public void recordIdleTime(long millisecondsIdle) {
		//noop
	}

	@Override
	public void recordSlowPath() {
		//noop
	}

	@Override
	public void recordFastPath() {
		//noop
	}

	@Override
	public void recordPendingSuccessAndLatency(long latencyMs) {
		pendingSuccessTimer.record(latencyMs, TimeUnit.MILLISECONDS);
	}

	@Override
	public void recordPendingFailureAndLatency(long latencyMs) {
		pendingErrorTimer.record(latencyMs, TimeUnit.MILLISECONDS);
	}

	@Override
	public void dispose() {
		REGISTRY.remove(connectionsLifetime);
		REGISTRY.remove(pendingSuccessTimer);
		REGISTRY.remove(pendingErrorTimer);
	}

	static Timer buildTimer(String id, String poolName, SocketAddress remoteAddress) {
		return Timer.builder(CONNECTIONS_LIFETIME.getName())
		            .tags(Tags.of(ConnectionProviderMeters.ConnectionProviderMetersTags.ID.asString(), id,
		                    ConnectionProviderMeters.ConnectionProviderMetersTags.REMOTE_ADDRESS.asString(), formatSocketAddress(remoteAddress),
		                    ConnectionProviderMeters.ConnectionProviderMetersTags.NAME.asString(), poolName))
		            .register(REGISTRY);
	}

	static Timer buildTimer(String id, String poolName, SocketAddress remoteAddress, String status) {
		return Timer.builder(PENDING_CONNECTIONS_TIME.getName())
		            .tags(Tags.of(ID.asString(), id, REMOTE_ADDRESS.asString(), formatSocketAddress(remoteAddress),
		                    NAME.asString(), poolName, STATUS.asString(), status))
		            .register(REGISTRY);
	}
}
