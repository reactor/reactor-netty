/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.transport;

import io.micrometer.common.docs.KeyName;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.docs.MeterDocumentation;

/**
 * {@link io.netty.buffer.ByteBufAllocator} meters.
 *
 * @author Violeta Georgieva
 * @since 1.1.0
 */
enum ByteBufAllocatorMeters implements MeterDocumentation {

	/**
	 * The actual bytes consumed by in-use buffers allocated from direct buffer pools.
	 */
	ACTIVE_DIRECT_MEMORY {
		@Override
		public String getName() {
			return "reactor.netty.bytebuf.allocator.active.direct.memory";
		}

		@Override
		public KeyName[] getKeyNames() {
			return ByteBufAllocatorMetersTags.values();
		}

		@Override
		public Meter.Type getType() {
			return Meter.Type.GAUGE;
		}
	},

	/**
	 * The actual bytes consumed by in-use buffers allocated from heap buffer pools.
	 */
	ACTIVE_HEAP_MEMORY {
		@Override
		public String getName() {
			return "reactor.netty.bytebuf.allocator.active.heap.memory";
		}

		@Override
		public KeyName[] getKeyNames() {
			return ByteBufAllocatorMetersTags.values();
		}

		@Override
		public Meter.Type getType() {
			return Meter.Type.GAUGE;
		}
	},

	/**
	 * The chunk size for an arena.
	 */
	CHUNK_SIZE {
		@Override
		public String getName() {
			return "reactor.netty.bytebuf.allocator.chunk.size";
		}

		@Override
		public KeyName[] getKeyNames() {
			return ByteBufAllocatorMetersTags.values();
		}

		@Override
		public Meter.Type getType() {
			return Meter.Type.GAUGE;
		}
	},

	/**
	 * The number of direct arenas.
	 */
	DIRECT_ARENAS {
		@Override
		public String getName() {
			return "reactor.netty.bytebuf.allocator.direct.arenas";
		}

		@Override
		public KeyName[] getKeyNames() {
			return ByteBufAllocatorMetersTags.values();
		}

		@Override
		public Meter.Type getType() {
			return Meter.Type.GAUGE;
		}
	},

	/**
	 * The number of heap arenas.
	 */
	HEAP_ARENAS {
		@Override
		public String getName() {
			return "reactor.netty.bytebuf.allocator.heap.arenas";
		}

		@Override
		public KeyName[] getKeyNames() {
			return ByteBufAllocatorMetersTags.values();
		}

		@Override
		public Meter.Type getType() {
			return Meter.Type.GAUGE;
		}
	},

	/**
	 * The size of the normal cache.
	 */
	NORMAL_CACHE_SIZE {
		@Override
		public String getName() {
			return "reactor.netty.bytebuf.allocator.normal.cache.size";
		}

		@Override
		public KeyName[] getKeyNames() {
			return ByteBufAllocatorMetersTags.values();
		}

		@Override
		public Meter.Type getType() {
			return Meter.Type.GAUGE;
		}
	},

	/**
	 * The size of the small cache.
	 */
	SMALL_CACHE_SIZE {
		@Override
		public String getName() {
			return "reactor.netty.bytebuf.allocator.small.cache.size";
		}

		@Override
		public KeyName[] getKeyNames() {
			return ByteBufAllocatorMetersTags.values();
		}

		@Override
		public Meter.Type getType() {
			return Meter.Type.GAUGE;
		}
	},

	/**
	 * The number of thread local caches.
	 */
	THREAD_LOCAL_CACHES {
		@Override
		public String getName() {
			return "reactor.netty.bytebuf.allocator.threadlocal.caches";
		}

		@Override
		public KeyName[] getKeyNames() {
			return ByteBufAllocatorMetersTags.values();
		}

		@Override
		public Meter.Type getType() {
			return Meter.Type.GAUGE;
		}
	},

	/**
	 * The number of bytes reserved by direct buffer allocator.
	 */
	USED_DIRECT_MEMORY {
		@Override
		public String getName() {
			return "reactor.netty.bytebuf.allocator.used.direct.memory";
		}

		@Override
		public KeyName[] getKeyNames() {
			return ByteBufAllocatorMetersTags.values();
		}

		@Override
		public Meter.Type getType() {
			return Meter.Type.GAUGE;
		}
	},

	/**
	 * The number of bytes reserved by heap buffer allocator.
	 */
	USED_HEAP_MEMORY {
		@Override
		public String getName() {
			return "reactor.netty.bytebuf.allocator.used.heap.memory";
		}

		@Override
		public KeyName[] getKeyNames() {
			return ByteBufAllocatorMetersTags.values();
		}

		@Override
		public Meter.Type getType() {
			return Meter.Type.GAUGE;
		}
	};

	enum ByteBufAllocatorMetersTags implements KeyName {

		/**
		 * ID.
		 */
		ID {
			@Override
			public String asString() {
				return "id";
			}
		},

		/**
		 * TYPE.
		 */
		TYPE {
			@Override
			public String asString() {
				return "type";
			}
		}
	}
}
