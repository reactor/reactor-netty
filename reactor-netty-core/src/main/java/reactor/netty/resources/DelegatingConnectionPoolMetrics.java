/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.resources;

import reactor.pool.InstrumentedPool;

final class DelegatingConnectionPoolMetrics implements ConnectionPoolMetrics {

	private final InstrumentedPool.PoolMetrics delegate;

	DelegatingConnectionPoolMetrics(InstrumentedPool.PoolMetrics delegate) {
		this.delegate = delegate;
	}

	@Override
	public int acquiredSize() {
		return delegate.acquiredSize();
	}

	@Override
	public int allocatedSize() {
		return delegate.allocatedSize();
	}

	@Override
	public int idleSize() {
		return delegate.idleSize();
	}

	@Override
	public int pendingAcquireSize() {
		return delegate.pendingAcquireSize();
	}

	@Override
	public int maxAllocatedSize() {
		return delegate.getMaxAllocatedSize();
	}

	@Override
	public int maxPendingAcquireSize() {
		return delegate.getMaxPendingAcquireSize();
	}
}
