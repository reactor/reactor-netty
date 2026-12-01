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
package reactor.netty.http.server;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.DefaultHttpRequest;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.handler.codec.http.cookie.ServerCookieDecoder;
import io.netty.handler.codec.http.cookie.ServerCookieEncoder;
import org.junit.jupiter.api.Test;
import reactor.netty.Connection;
import reactor.netty.ConnectionObserver;
import reactor.netty.channel.AbortedException;
import reactor.netty.http.logging.ReactorNettyHttpMessageLogFactory;
import reactor.netty.transport.AddressUtils;
import reactor.test.StepVerifier;

import java.nio.channels.ClosedChannelException;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static reactor.netty.http.server.HttpServerFormDecoderProvider.DEFAULT_FORM_DECODER_SPEC;

/**
 * Unit tests for {@link HttpServerOperations}.
 */
class HttpServerOperationsTest {

	@Test
	void thenWhenTerminatedBetweenActiveCheckAndWriteFailsWithAbortedException() {
		EmbeddedChannel channel = new EmbeddedChannel();
		AtomicBoolean terminateOnSend = new AtomicBoolean(true);
		TestHttpServerOperations ops = new TestHttpServerOperations(channel, terminateOnSend);
		ops.bind();

		StepVerifier.create(ops.status(HttpResponseStatus.OK)
				.header(HttpHeaderNames.CONTENT_LENGTH, "0")
				.then())
				.expectErrorSatisfies(err -> assertThat(err)
						.isInstanceOf(AbortedException.class)
						.hasCauseInstanceOf(ClosedChannelException.class))
				.verify();

		assertThat(ops.channel()).isNotSameAs(channel);
		channel.finishAndReleaseAll();
	}

	@Test
	void thenStreamingWhenTerminatedBetweenActiveCheckAndWriteFailsWithAbortedException() {
		EmbeddedChannel channel = new EmbeddedChannel();
		AtomicBoolean terminateOnSend = new AtomicBoolean(true);
		TestHttpServerOperations ops = new TestHttpServerOperations(channel, terminateOnSend);
		ops.bind();

		StepVerifier.create(ops.status(HttpResponseStatus.OK).then())
				.expectErrorSatisfies(err -> assertThat(err)
						.isInstanceOf(AbortedException.class)
						.hasCauseInstanceOf(ClosedChannelException.class))
				.verify();

		assertThat(ops.channel()).isNotSameAs(channel);
		channel.finishAndReleaseAll();
	}

	@Test
	void onOutboundCompleteWhenTerminatedDoesNotThrowAndReleasesResponse() {
		EmbeddedChannel channel = new EmbeddedChannel();
		TestHttpServerOperations ops = new TestHttpServerOperations(channel, new AtomicBoolean(false));

		ByteBuf content = Unpooled.buffer(8).writeInt(42);
		DefaultFullHttpResponse fullResponse = new DefaultFullHttpResponse(
				HttpVersion.HTTP_1_1, HttpResponseStatus.OK, content);
		ops.fullHttpResponse = fullResponse;

		ops.bind();
		ops.terminateForTest();
		assertThat(ops.channel()).isNotSameAs(channel);
		ops.onOutboundComplete();

		assertThat(fullResponse.refCnt()).isZero();
		assertThat(ops.hasSentBodyForTest()).isTrue();
		channel.finishAndReleaseAll();
	}

	@Test
	void onOutboundCompleteAfterHeadersSentWhenTerminatedDoesNotThrow() {
		EmbeddedChannel channel = new EmbeddedChannel();
		TestHttpServerOperations ops = new TestHttpServerOperations(channel, new AtomicBoolean(false));
		ops.bind();
		assertThat(ops.markSentHeadersForTest()).isTrue();

		ops.terminateForTest();
		assertThat(ops.channel()).isNotSameAs(channel);
		ops.onOutboundComplete();

		assertThat(ops.hasSentBodyForTest()).isTrue();
		channel.finishAndReleaseAll();
	}

	private static final class TestHttpServerOperations extends HttpServerOperations {

		private final AtomicBoolean terminateOnAfterMarkSentHeaders;

		TestHttpServerOperations(EmbeddedChannel channel, AtomicBoolean terminateOnAfterMarkSentHeaders) {
			super(Connection.from(channel),
					ConnectionObserver.emptyListener(),
					new DefaultHttpRequest(HttpVersion.HTTP_1_1, HttpMethod.GET, "/"),
					null,
					null,
					new ConnectionInfo(
							AddressUtils.createUnresolved("localhost", 80),
							"localhost",
							80,
							AddressUtils.createUnresolved("localhost", 9999),
							"http",
							true),
					ServerCookieDecoder.STRICT,
					ServerCookieEncoder.STRICT,
					DEFAULT_FORM_DECODER_SPEC,
					ReactorNettyHttpMessageLogFactory.INSTANCE,
					false,
					null,
					null,
					null,
					false,
					Instant.now(),
					true);
			this.terminateOnAfterMarkSentHeaders = terminateOnAfterMarkSentHeaders;
		}

		@Override
		protected void afterMarkSentHeaders() {
			if (terminateOnAfterMarkSentHeaders.compareAndSet(true, false)) {
				terminate();
			}
			super.afterMarkSentHeaders();
		}

		void terminateForTest() {
			terminate();
		}

		boolean hasSentBodyForTest() {
			return hasSentBody();
		}

		boolean markSentHeadersForTest() {
			return markSentHeaders();
		}
	}
}
