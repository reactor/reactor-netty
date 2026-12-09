/*
 * Copyright (c) 2011-2026 VMware, Inc. or its affiliates, All Rights Reserved.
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

import java.net.SocketAddress;
import java.util.concurrent.atomic.AtomicIntegerFieldUpdater;
import java.util.function.Supplier;

import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import io.netty.channel.EventLoop;
import io.netty.handler.codec.compression.ZlibCodecFactory;
import io.netty.handler.codec.http.DefaultFullHttpRequest;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaders;
import io.netty.handler.codec.http.HttpRequest;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.LastHttpContent;
import io.netty.handler.codec.http.websocketx.CloseWebSocketFrame;
import io.netty.handler.codec.http.websocketx.PingWebSocketFrame;
import io.netty.handler.codec.http.websocketx.PongWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketCloseStatus;
import io.netty.handler.codec.http.websocketx.WebSocketServerHandshakeException;
import io.netty.handler.codec.http.websocketx.WebSocketServerHandshaker;
import io.netty.handler.codec.http.websocketx.WebSocketServerHandshakerFactory;
import io.netty.handler.codec.http.websocketx.extensions.WebSocketServerExtensionHandler;
import io.netty.handler.codec.http.websocketx.extensions.compression.DeflateFrameServerExtensionHandshaker;
import io.netty.handler.codec.http.websocketx.extensions.compression.PerMessageDeflateServerExtensionHandshaker;
import org.jspecify.annotations.Nullable;
import org.reactivestreams.Publisher;
import org.reactivestreams.Subscriber;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.netty.FutureMono;
import reactor.netty.NettyOutbound;
import reactor.netty.NettyPipeline;
import reactor.netty.channel.ChannelOperations;
import reactor.netty.http.HttpOperations;
import reactor.netty.http.websocket.WebsocketInbound;
import reactor.netty.http.websocket.WebsocketOutbound;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

import static io.netty.handler.codec.http.websocketx.extensions.compression.DeflateFrameServerExtensionHandshaker.DEFAULT_COMPRESSION_LEVEL;
import static io.netty.handler.codec.http.websocketx.extensions.compression.PerMessageDeflateServerExtensionHandshaker.MAX_WINDOW_SIZE;
import static reactor.netty.ReactorNetty.format;

/**
 * Conversion between Netty types and Reactor types ({@link HttpOperations}.
 *
 * @author Stephane Maldini
 * @author Simon Baslé
 * @author LivingLikeKrillin
 */
class WebsocketServerOperations extends HttpServerOperations
		implements WebsocketInbound, WebsocketOutbound {

	@Nullable WebSocketServerHandshaker       handshakerHttp11;
	final ChannelPromise                      handshakerResult;
	final Sinks.One<WebSocketCloseStatus>     onCloseState;
	final boolean                             proxyPing;

	@Nullable AbstractWebSocketServerMetricsHandler micrometerWsHandler;

	volatile int closeSent;

	static final String INBOUND_CANCEL_LOG = "WebSocket server inbound receiver cancelled, closing Websocket.";

	WebsocketServerOperations(String wsUrl, WebsocketServerSpec websocketServerSpec, HttpServerOperations replaced) {
		super(replaced);
		this.proxyPing = websocketServerSpec.handlePing();

		onCloseState = Sinks.unsafe().one();
		Channel channel = replaced.channel();
		handshakerResult = channel.newPromise();
		EventLoop eventLoop = channel.eventLoop();
		if (eventLoop.inEventLoop()) {
			try {
				initHandshaker(wsUrl, websocketServerSpec, replaced);
			}
			catch (Exception e) {
				recordHandshakeFailure(channel);
				handshakerResult.tryFailure(e);
			}
		}
		else {
			try {
				eventLoop.execute(() -> {
					try {
						initHandshaker(wsUrl, websocketServerSpec, replaced);
					}
					catch (Exception e) {
						recordHandshakeFailure(channel);
						handshakerResult.tryFailure(e);
					}
				});
			}
			catch (RuntimeException e) {
				handshakerResult.setFailure(e);
			}
		}
	}

	void initHandshaker(String wsUrl, WebsocketServerSpec websocketServerSpec, HttpServerOperations replaced) {
		Channel channel = replaced.channel();

		// Handshake
		WebSocketServerHandshakerFactory wsFactory =
				new WebSocketServerHandshakerFactory(wsUrl, websocketServerSpec.protocols(), true, websocketServerSpec.maxFramePayloadLength());
		handshakerHttp11 = wsFactory.newHandshaker(replaced.nettyRequest);
		if (handshakerHttp11 == null) {
			Throwable throwable = new WebSocketServerHandshakeException("Websocket version [" +
					replaced.requestHeaders().get(HttpHeaderNames.SEC_WEBSOCKET_VERSION) +
					"] is not supported");
			WebSocketServerHandshakerFactory.sendUnsupportedVersionResponse(channel)
					.addListener(f -> handshakerResult.setFailure(throwable));
		}
		else {
			removeHandler(NettyPipeline.HttpTrafficHandler);
			removeHandler(NettyPipeline.AccessLogHandler);
			ChannelHandler handler = channel.pipeline().get(NettyPipeline.HttpMetricsHandler);
			if (handler != null) {
				replaceHandler(NettyPipeline.HttpMetricsHandler,
						new WebsocketHttpServerMetricsHandler((AbstractHttpServerMetricsHandler) handler));
				swapMetricsHandler((AbstractHttpServerMetricsHandler) handler, replaced);
			}

			HttpRequest request = new DefaultFullHttpRequest(replaced.version(),
					replaced.method(),
					replaced.uri());

			request.headers()
			       .set(replaced.nettyRequest.headers());

			if (websocketServerSpec.compress()) {
				removeHandler(NettyPipeline.CompressionHandler);

				PerMessageDeflateServerExtensionHandshaker perMessageDeflateServerExtensionHandshaker =
						new PerMessageDeflateServerExtensionHandshaker(6, ZlibCodecFactory.isSupportingWindowSizeAndMemLevel(),
								MAX_WINDOW_SIZE, websocketServerSpec.compressionAllowServerNoContext(),
								websocketServerSpec.compressionPreferredClientNoContext(), websocketServerSpec.maxDecompressionBufferSize());
				WebSocketServerExtensionHandler wsServerExtensionHandler =
						new WebSocketServerExtensionHandler(
								perMessageDeflateServerExtensionHandshaker,
								new DeflateFrameServerExtensionHandshaker(DEFAULT_COMPRESSION_LEVEL, websocketServerSpec.maxDecompressionBufferSize()));
				try {
					ChannelPipeline pipeline = channel.pipeline();
					wsServerExtensionHandler.channelRead(pipeline.context(NettyPipeline.ReactiveBridge), request);

					String baseName = null;
					if (pipeline.get(NettyPipeline.HttpCodec) != null) {
						baseName = NettyPipeline.HttpCodec;
					}
					else {
						ChannelHandler httpServerCodec = pipeline.get(HttpServerCodec.class);
						if (httpServerCodec != null) {
							baseName = pipeline.context(httpServerCodec).name();
						}
					}

					pipeline.addAfter(baseName, NettyPipeline.WsCompressionHandler, wsServerExtensionHandler);
				}
				catch (Throwable e) {
					log.error(format(channel(), ""), e);
				}
			}

			recordHandshakeStart(channel);
			handshakerHttp11.handshake(channel,
			                     request,
			                     replaced.responseHeaders
			                             .remove(HttpHeaderNames.TRANSFER_ENCODING),
			                     channel.newPromise())
			          .addListener(f -> {
			              try {
			                  if (replaced.rebind(this)) {
			                      markPersistent(false);
			                      // This change is needed after the Netty change https://github.com/netty/netty/pull/11966
			                      channel.read();
			                  }
			                  else if (log.isDebugEnabled()) {
			                      log.debug(format(channel, "Cannot bind WebsocketServerOperations after the handshake."));
			                  }
			              }
			              finally {
			                  // Notify subscribers only after the websocket operations have been bound
			                  if (f.isSuccess()) {
			                      recordHandshakeComplete(channel, "101");
			                      handshakerResult.trySuccess();
			                  }
			                  else {
			                      recordHandshakeFailure(channel);
			                      handshakerResult.tryFailure(f.cause());
			                  }
			              }
			          });
		}
	}

	@Override
	public NettyOutbound send(Publisher<? extends ByteBuf> dataStream) {
		return sendObject(Flux.from(dataStream).map(bytebufToWebsocketFrame));
	}

	@Override
	public HttpHeaders headers() {
		return requestHeaders();
	}

	@Override
	@SuppressWarnings({"FutureReturnValueIgnored", "ReferenceEquality"})
	public void onInboundNext(ChannelHandlerContext ctx, Object frame) {
		if (frame instanceof CloseWebSocketFrame && ((CloseWebSocketFrame) frame).isFinalFragment()) {
			if (log.isDebugEnabled()) {
				log.debug(format(channel(), "CloseWebSocketFrame detected. Closing Websocket"));
			}
			CloseWebSocketFrame closeFrame = new CloseWebSocketFrame(true, ((CloseWebSocketFrame) frame).rsv(),
					((CloseWebSocketFrame) frame).content());
			if (closeFrame.statusCode() != -1) {
				// terminate() will invoke onInboundComplete()
				sendCloseNow(closeFrame, f -> terminate());
			}
			else {
				// terminate() will invoke onInboundComplete()
				sendCloseNow(closeFrame, WebSocketCloseStatus.EMPTY, f -> terminate());
			}
			return;
		}
		if (!this.proxyPing && frame instanceof PingWebSocketFrame) {
			//"FutureReturnValueIgnored" this is deliberate
			ctx.writeAndFlush(new PongWebSocketFrame(((PingWebSocketFrame) frame).content()));
			ctx.read();
			return;
		}
		if (frame != LastHttpContent.EMPTY_LAST_CONTENT) {
			super.onInboundNext(ctx, frame);
		}
	}

	@Override
	protected void onOutboundComplete() {
	}

	@Override
	protected void onOutboundError(Throwable err) {
		if (channel().isActive()) {
			if (log.isDebugEnabled()) {
				log.debug(format(channel(), "Outbound error happened"), err);
			}
			// Outbound errors do not reach exceptionCaught
			recordOutboundError(channel());
			sendCloseNow(new CloseWebSocketFrame(WebSocketCloseStatus.PROTOCOL_ERROR),
					f -> terminate());
		}
	}

	@Override
	protected void onInboundCancel() {
		if (log.isDebugEnabled()) {
			log.debug(format(channel(), INBOUND_CANCEL_LOG));
		}
		sendCloseNow(new CloseWebSocketFrame(), WebSocketCloseStatus.ABNORMAL_CLOSURE, f -> terminate());
	}

	@Override
	public Mono<Void> sendClose() {
		return sendClose(CloseWebSocketFrame::new);
	}

	@Override
	public Mono<Void> sendClose(int rsv) {
		return sendClose(() -> new CloseWebSocketFrame(true, rsv));
	}

	@Override
	public Mono<Void> sendClose(int statusCode, @Nullable String reasonText) {
		requireValidStatusCode(statusCode);
		return sendClose(() -> new CloseWebSocketFrame(statusCode, reasonText));
	}

	@Override
	public Mono<Void> sendClose(int rsv, int statusCode, @Nullable String reasonText) {
		requireValidStatusCode(statusCode);
		return sendClose(() -> new CloseWebSocketFrame(true, rsv, statusCode, reasonText));
	}

	@Override
	@SuppressWarnings("unchecked")
	public Mono<WebSocketCloseStatus> receiveCloseStatus() {
		return onCloseState.asMono().or((Mono) onTerminate());
	}

	Mono<Void> sendClose(Supplier<CloseWebSocketFrame> frameSupplier) {
		if (CLOSE_SENT.get(this) == 0) {
			// The frame is created on subscribe, so that there is nothing to release when the Mono is not subscribed
			return FutureMono.deferFuture(() -> {
				// Read the channel once, terminate() might replace it concurrently with a channel without an event loop
				Channel channel = channel();
				if (!channel.isActive()) {
					// The connection is closed or terminated, there is nothing to send
					return channel.newSucceededFuture();
				}
				if (CLOSE_SENT.getAndSet(this, 1) == 0) {
					CloseWebSocketFrame frame = frameSupplier.get();
					discard();
					// EmitResult is ignored as CLOSE_SENT guarantees that there will be only one emission
					// Whether there are subscribers or the subscriber cancels is not of interest
					// Evaluated EmitResult: FAIL_TERMINATED, FAIL_OVERFLOW, FAIL_CANCELLED, FAIL_NON_SERIALIZED
					// FAIL_ZERO_SUBSCRIBER
					onCloseState.tryEmitValue(new WebSocketCloseStatus(frame.statusCode(), frame.reasonText()));
					return channel.writeAndFlush(frame)
					              .addListener(ChannelFutureListener.CLOSE);
				}
				return channel.newSucceededFuture();
			});
		}
		return Mono.empty();
	}
	void sendCloseNow(CloseWebSocketFrame frame, ChannelFutureListener listener) {
		sendCloseNow(frame, new WebSocketCloseStatus(frame.statusCode(), frame.reasonText()), listener);
	}

	@SuppressWarnings("FutureReturnValueIgnored")
	void sendCloseNow(CloseWebSocketFrame frame, WebSocketCloseStatus closeStatus, ChannelFutureListener listener) {
		if (!frame.isFinalFragment()) {
			//"FutureReturnValueIgnored" this is deliberate
			channel().writeAndFlush(frame);
			return;
		}
		if (CLOSE_SENT.getAndSet(this, 1) == 0) {
			// EmitResult is ignored as CLOSE_SENT guarantees that there will be only one emission
			// Whether there are subscribers or the subscriber cancels is not of interest
			// Evaluated EmitResult: FAIL_TERMINATED, FAIL_OVERFLOW, FAIL_CANCELLED, FAIL_NON_SERIALIZED
			// FAIL_ZERO_SUBSCRIBER
			onCloseState.tryEmitValue(closeStatus);
			channel().writeAndFlush(frame)
			         .addListener(listener);
		}
		else {
			frame.release();
		}
	}

	@Override
	public boolean isWebsocket() {
		return true;
	}

	@Override
	public @Nullable String selectedSubprotocol() {
		return handshakerHttp11 != null ? handshakerHttp11.selectedSubprotocol() : null;
	}

	Subscriber<Void> websocketSubscriber(ContextView contextView) {
		return new WebsocketSubscriber(this, Context.of(contextView));
	}

	void swapMetricsHandler(AbstractHttpServerMetricsHandler handler, HttpServerOperations replaced) {
		Channel channel = channel();

		String rawPath = resolvePath(this);
		String resolvedPath = handler.uriTagValue != null ? handler.uriTagValue.apply(rawPath) : rawPath;
		ContextView ctxView = currentContext();
		// Use remoteSocketAddress() in order to obtain UDS info
		SocketAddress remoteAddress = replaced.remoteSocketAddress();
		String httpMethod = handler.methodTagValue.apply(replaced.method().name());

		AbstractWebSocketServerMetricsHandler wsHandler;
		if (handler instanceof MicrometerHttpServerMetricsHandler) {
			wsHandler = new MicrometerWebSocketServerMetricsHandler(
					MicrometerWebSocketServerMetricsRecorder.INSTANCE, remoteAddress, resolvedPath, ctxView, httpMethod);
		}
		else if (handler instanceof ContextAwareHttpServerMetricsHandler) {
			ContextAwareHttpServerMetricsHandler ctxHandler = (ContextAwareHttpServerMetricsHandler) handler;
			ContextAwareWebSocketServerMetricsRecorder wsRecorder;
			if (ctxHandler.recorder instanceof ContextAwareWebSocketServerMetricsRecorder) {
				wsRecorder = (ContextAwareWebSocketServerMetricsRecorder) ctxHandler.recorder;
			}
			else {
				wsRecorder = new DefaultContextAwareWebSocketServerMetricsRecorder(ctxHandler.recorder);
			}
			wsHandler = new ContextAwareWebSocketServerMetricsHandler(
					wsRecorder, remoteAddress, resolvedPath, ctxView, httpMethod);
		}
		else if (handler instanceof HttpServerMetricsHandler) {
			HttpServerMetricsHandler plainHandler = (HttpServerMetricsHandler) handler;
			WebSocketServerMetricsRecorder wsRecorder;
			if (plainHandler.recorder instanceof WebSocketServerMetricsRecorder) {
				wsRecorder = (WebSocketServerMetricsRecorder) plainHandler.recorder;
			}
			else {
				wsRecorder = new DefaultWebSocketServerMetricsRecorder(plainHandler.recorder);
			}
			wsHandler = new WebSocketServerMetricsHandler(
					wsRecorder, remoteAddress, resolvedPath, ctxView, httpMethod);
		}
		else {
			return;
		}
		this.micrometerWsHandler = wsHandler;
		channel.pipeline().addBefore(NettyPipeline.ReactiveBridge, NettyPipeline.WsMetricsHandler, wsHandler);
	}

	void updateMetricsContext(ContextView contextView) {
		Channel channel = channel();
		try {
			if (micrometerWsHandler instanceof ContextAwareWebSocketServerMetricsHandler) {
				((ContextAwareWebSocketServerMetricsHandler) micrometerWsHandler).contextView(contextView);
			}
		}
		catch (RuntimeException e) {
			if (log.isWarnEnabled()) {
				log.warn(format(channel, "Exception caught while recording metrics."), e);
			}
		}
	}

	void recordHandshakeStart(Channel channel) {
		if (micrometerWsHandler == null) {
			return;
		}
		try {
			micrometerWsHandler.startHandshake(channel);
		}
		catch (RuntimeException e) {
			if (log.isWarnEnabled()) {
				log.warn(format(channel, "Exception caught while recording metrics."), e);
			}
		}
	}

	void recordHandshakeComplete(Channel channel, String status) {
		if (micrometerWsHandler == null) {
			return;
		}
		try {
			micrometerWsHandler.recordHandshakeComplete(channel, status);
		}
		catch (RuntimeException e) {
			if (log.isWarnEnabled()) {
				log.warn(format(channel, "Exception caught while recording metrics."), e);
			}
		}
	}

	void recordHandshakeFailure(Channel channel) {
		// Nothing to record when the failure happens before the handshake is started
		if (micrometerWsHandler == null || micrometerWsHandler.handshakeStartTime == 0) {
			return;
		}
		try {
			micrometerWsHandler.recordHandshakeFailure(channel);
		}
		catch (RuntimeException e) {
			if (log.isWarnEnabled()) {
				log.warn(format(channel, "Exception caught while recording metrics."), e);
			}
		}
	}

	void recordOutboundError(Channel channel) {
		if (micrometerWsHandler == null) {
			return;
		}
		try {
			micrometerWsHandler.recordException();
		}
		catch (RuntimeException e) {
			if (log.isWarnEnabled()) {
				log.warn(format(channel, "Exception caught while recording metrics."), e);
			}
		}
	}

	static String resolvePath(HttpServerOperations ops) {
		try {
			return ops.fullPath();
		}
		catch (Exception e) {
			return "/bad-request";
		}
	}

	/**
	 * The close frame is created on subscribe, so the status code is checked here
	 * in order to keep throwing {@link IllegalArgumentException} when {@code sendClose} is invoked.
	 */
	static void requireValidStatusCode(int statusCode) {
		if (!WebSocketCloseStatus.isValidStatusCode(statusCode)) {
			throw new IllegalArgumentException("WebSocket close status code does NOT comply with RFC-6455: " + statusCode);
		}
	}

	static final AtomicIntegerFieldUpdater<WebsocketServerOperations> CLOSE_SENT =
			AtomicIntegerFieldUpdater.newUpdater(WebsocketServerOperations.class,
					"closeSent");

	/**
	 * Replaces the {@code HttpMetricsHandler} slot after a WebSocket upgrade: it stops recording HTTP
	 * request/response metrics (the exchange is over) while still carrying the connection/stream close
	 * accounting via {@link #recordInactiveConnectionOrStream}. For the Micrometer recorder the
	 * {@code ChannelMetricsHandler} is not present in the pipeline (see {@code HttpServerConfig}), so this
	 * slot is the sole owner of that accounting.
	 */
	static final class WebsocketHttpServerMetricsHandler extends AbstractHttpServerMetricsHandler {

		final HttpServerMetricsRecorder recorder;

		WebsocketHttpServerMetricsHandler(AbstractHttpServerMetricsHandler copy) {
			super(copy);
			this.recorder = copy.recorder();
		}

		@Override
		public void channelActive(ChannelHandlerContext ctx) {
			ctx.fireChannelActive();
		}

		@Override
		public void channelInactive(ChannelHandlerContext ctx) {
			try {
				if (channelOpened && recorder instanceof MicrometerHttpServerMetricsRecorder) {
					// For custom user recorders, we don't propagate the channelInactive event, because this will be done
					// by the ChannelMetricsHandler itself. ChannelMetricsHandler is only present when the recorder is
					// not our MicrometerHttpServerMetricsRecorder. See HttpServerConfig class.
					channelOpened = false;
					// Always use the real connection local address without any proxy information
					recorder.recordServerConnectionClosed(ctx.channel().localAddress());
				}

				// Dispatch on the channel type as the base handler does: an Http2StreamChannel close is a stream close.
				ChannelOperations<?, ?> channelOps = ChannelOperations.get(ctx.channel());
				HttpServerOperations ops = null;
				if (channelOps instanceof HttpServerOperations) {
					ops = (HttpServerOperations) channelOps;
				}
				recordInactiveConnectionOrStream(ctx.channel(), ops);
			}
			catch (RuntimeException e) {
				// Allow request-response exchange to continue, unaffected by metrics problem
				if (log.isWarnEnabled()) {
					log.warn(format(ctx.channel(), "Exception caught while recording metrics."), e);
				}
			}
			finally {
				ctx.fireChannelInactive();
			}
		}

		@Override
		public void channelRead(ChannelHandlerContext ctx, Object msg) {
			ctx.fireChannelRead(msg);
		}

		@Override
		public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
			ctx.fireExceptionCaught(cause);
		}

		@Override
		@SuppressWarnings("FutureReturnValueIgnored")
		public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) {
			//"FutureReturnValueIgnored" this is deliberate
			ctx.write(msg, promise);
		}

		@Override
		public HttpServerMetricsRecorder recorder() {
			return recorder;
		}
	}
}
