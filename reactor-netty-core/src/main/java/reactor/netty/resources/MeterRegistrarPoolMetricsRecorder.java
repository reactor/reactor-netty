/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.resources;

import reactor.netty.resources.ConnectionProvider.MeterRegistrar;
import reactor.pool.PoolMetricsRecorder;

import java.net.SocketAddress;

/**
 * A {@link PoolMetricsRecorder} that bridges pending acquisition latencies and connection lifetime
 * durations to a user-provided {@link MeterRegistrar}. This allows custom registrars to receive the
 * {@code pending.connections.time} and {@code connections.lifetime} data that is otherwise only
 * available to the built-in Micrometer integration.
 *
 * @author ejhnsn
 * @since 1.3.7
 */
final class MeterRegistrarPoolMetricsRecorder implements PoolMetricsRecorder {

	final MeterRegistrar registrar;
	final String poolName;
	final String id;
	final SocketAddress remoteAddress;

	MeterRegistrarPoolMetricsRecorder(MeterRegistrar registrar, String poolName, String id, SocketAddress remoteAddress) {
		this.registrar = registrar;
		this.poolName = poolName;
		this.id = id;
		this.remoteAddress = remoteAddress;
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
		registrar.recordConnectionLifetime(poolName, id, remoteAddress, millisecondsSinceAllocation);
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
		registrar.recordPendingAcquireSuccess(poolName, id, remoteAddress, latencyMs);
	}

	@Override
	public void recordPendingFailureAndLatency(long latencyMs) {
		registrar.recordPendingAcquireFailure(poolName, id, remoteAddress, latencyMs);
	}
}
