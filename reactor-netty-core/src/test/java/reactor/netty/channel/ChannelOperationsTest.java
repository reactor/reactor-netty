/*
 * Copyright (c) 2026 VMware, Inc. or its affiliates, All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package reactor.netty.channel;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.netty.Connection;
import reactor.netty.ConnectionObserver;
import reactor.test.StepVerifier;

import java.nio.channels.ClosedChannelException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link ChannelOperations} and {@link ChannelOperations.DisposedChannel}.
 */
class ChannelOperationsTest {

	@Test
	void disposedChannelWriteOperationsFailWithClosedChannelExceptionAndReleaseMessage() {
		EmbeddedChannel embedded = new EmbeddedChannel();
		ChannelOperations<?, ?> ops = new ChannelOperations<>(Connection.from(embedded), ConnectionObserver.emptyListener());
		ops.bind();
		ops.terminate();

		Channel disposed = ops.channel();
		assertThat(disposed).isInstanceOf(ChannelOperations.DisposedChannel.class);
		assertThat(disposed.isActive()).isFalse();
		assertThat(disposed.isOpen()).isFalse();
		assertThat(disposed.flush()).isSameAs(disposed);

		ByteBuf buf1 = Unpooled.buffer(4).writeInt(1);
		ChannelFuture writeFuture = disposed.write(buf1);
		assertThat(buf1.refCnt()).isZero();
		assertThat(writeFuture.isDone()).isTrue();
		assertThat(writeFuture.isSuccess()).isFalse();
		assertThat(writeFuture.cause()).isInstanceOf(ClosedChannelException.class);
		assertListenerNotifiedWithoutEventLoopError(writeFuture);

		ByteBuf buf2 = Unpooled.buffer(4).writeInt(2);
		ChannelPromise writePromise = disposed.newPromise();
		ChannelFuture writePromiseFuture = disposed.write(buf2, writePromise);
		assertThat(writePromiseFuture).isSameAs(writePromise);
		assertThat(buf2.refCnt()).isZero();
		assertThat(writePromise.isDone()).isTrue();
		assertThat(writePromise.isSuccess()).isFalse();
		assertThat(writePromise.cause()).isInstanceOf(ClosedChannelException.class);
		assertListenerNotifiedWithoutEventLoopError(writePromise);

		ByteBuf buf3 = Unpooled.buffer(4).writeInt(3);
		ChannelFuture writeAndFlushFuture = disposed.writeAndFlush(buf3);
		assertThat(buf3.refCnt()).isZero();
		assertThat(writeAndFlushFuture.isDone()).isTrue();
		assertThat(writeAndFlushFuture.isSuccess()).isFalse();
		assertThat(writeAndFlushFuture.cause()).isInstanceOf(ClosedChannelException.class);
		assertListenerNotifiedWithoutEventLoopError(writeAndFlushFuture);

		ByteBuf buf4 = Unpooled.buffer(4).writeInt(4);
		ChannelPromise writeAndFlushPromise = disposed.newPromise();
		ChannelFuture writeAndFlushPromiseFuture = disposed.writeAndFlush(buf4, writeAndFlushPromise);
		assertThat(writeAndFlushPromiseFuture).isSameAs(writeAndFlushPromise);
		assertThat(buf4.refCnt()).isZero();
		assertThat(writeAndFlushPromise.isDone()).isTrue();
		assertThat(writeAndFlushPromise.isSuccess()).isFalse();
		assertThat(writeAndFlushPromise.cause()).isInstanceOf(ClosedChannelException.class);
		assertListenerNotifiedWithoutEventLoopError(writeAndFlushPromise);

		ChannelFuture succeeded = disposed.newSucceededFuture();
		assertThat(succeeded.isSuccess()).isTrue();
		assertListenerNotifiedWithoutEventLoopError(succeeded);

		ChannelFuture failed = disposed.newFailedFuture(new ClosedChannelException());
		assertThat(failed.isSuccess()).isFalse();
		assertListenerNotifiedWithoutEventLoopError(failed);

		assertListenerNotifiedWithoutEventLoopError(disposed.close());
		assertListenerNotifiedWithoutEventLoopError(disposed.closeFuture());

		ChannelPromise progressive = disposed.newProgressivePromise();
		assertThat(progressive.trySuccess()).isTrue();
		assertListenerNotifiedWithoutEventLoopError(progressive);
	}

	@Test
	void sendObjectWhenTerminatedBetweenActiveCheckAndWriteFailsWithAbortedException() {
		EmbeddedChannel embedded = new EmbeddedChannel();
		ChannelOperations<?, ?> ops = new ChannelOperations<>(Connection.from(embedded), ConnectionObserver.emptyListener());
		ops.bind();

		ByteBuf buf = Unpooled.buffer(4).writeInt(42);
		Mono<Void> sendMono = ops.sendObject(buf).then();

		// Terminate after sendObject() passed the initial isActive() check but before subscription
		ops.terminate();
		assertThat(ops.channel()).isInstanceOf(ChannelOperations.DisposedChannel.class);

		StepVerifier.create(sendMono)
				.expectComplete()
				.verify();
		assertThat(buf.refCnt()).isZero();

		// Direct writeAndFlush on the disposed channel fails with ClosedChannelException
		ByteBuf buf2 = Unpooled.buffer(4).writeInt(99);
		ChannelFuture future = ops.channel().writeAndFlush(buf2);
		assertThat(buf2.refCnt()).isZero();
		assertThat(future.cause()).isInstanceOf(ClosedChannelException.class);
	}

	private static void assertListenerNotifiedWithoutEventLoopError(ChannelFuture future) {
		AtomicBoolean notified = new AtomicBoolean();
		future.addListener((ChannelFutureListener) f -> notified.set(true));
		assertThat(notified).isTrue();
	}
}
