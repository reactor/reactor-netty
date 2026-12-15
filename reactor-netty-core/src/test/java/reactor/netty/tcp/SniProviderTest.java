/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.tcp;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.codec.DecoderException;
import io.netty.util.AsyncMapping;
import io.netty.util.concurrent.Promise;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SniProviderTest {

	static final AsyncMapping<String, SslProvider> UNUSED_MAPPING = (input, promise) -> promise.setSuccess(null);

	/**
	 * Reproduces https://github.com/reactor/reactor-netty/issues/4229: when the connection is closed
	 * (TCP FIN) before the SNI lookup completes, the lookup callback runs against an already inactive
	 * channel. The handler must then short-circuit silently instead of propagating a misleading decode
	 * error down the pipeline.
	 */
	@Test
	void onLookupCompleteIsSilentWhenChannelInactive() {
		SniProvider.SniHandler handler = new SniProvider(UNUSED_MAPPING, 0).newSniHandler();
		EmbeddedChannel channel = new EmbeddedChannel(handler);
		try {
			ChannelHandlerContext ctx = channel.pipeline().context(handler);

			channel.close();
			assertThat(channel.isActive()).isFalse();

			Promise<SslProvider> future = channel.eventLoop().newPromise();
			future.setFailure(new DecoderException("failed to get the SslContext for example.com"));

			assertThatCode(() -> handler.onLookupComplete(ctx, "example.com", future))
					.doesNotThrowAnyException();
		}
		finally {
			channel.finishAndReleaseAll();
		}
	}

	@Test
	void onLookupCompletePropagatesFailureWhenChannelActive() {
		SniProvider.SniHandler handler = new SniProvider(UNUSED_MAPPING, 0).newSniHandler();
		EmbeddedChannel channel = new EmbeddedChannel(handler);
		try {
			ChannelHandlerContext ctx = channel.pipeline().context(handler);
			assertThat(channel.isActive()).isTrue();

			Promise<SslProvider> future = channel.eventLoop().newPromise();
			future.setFailure(new DecoderException(
					"failed to get the SslContext for example.com: the SNI mapping returned null"));

			assertThatThrownBy(() -> handler.onLookupComplete(ctx, "example.com", future))
					.isInstanceOf(DecoderException.class)
					.hasMessageContaining("the SNI mapping returned null");
		}
		finally {
			channel.finishAndReleaseAll();
		}
	}
}
