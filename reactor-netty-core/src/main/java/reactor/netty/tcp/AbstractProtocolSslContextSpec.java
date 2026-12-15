/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.tcp;

import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;

import javax.net.ssl.SSLException;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * SslContext builder that provides, specific for protocol, default configuration.
 *
 * @author Violeta Georgieva
 * @since 1.0.6
 */
public abstract class AbstractProtocolSslContextSpec<T extends AbstractProtocolSslContextSpec<T>>
		implements SslProvider.ProtocolSslContextSpec, Supplier<T> {

	final SslContextBuilder sslContextBuilder;

	protected AbstractProtocolSslContextSpec(SslContextBuilder sslContextBuilder) {
		this.sslContextBuilder = sslContextBuilder;
		configure(defaultConfiguration());
	}

	protected abstract Consumer<SslContextBuilder> defaultConfiguration();

	@Override
	public T configure(Consumer<SslContextBuilder> sslCtxBuilder) {
		Objects.requireNonNull(sslCtxBuilder, "sslCtxBuilder");
		sslCtxBuilder.accept(sslContextBuilder);
		return get();
	}

	@Override
	public SslContext sslContext() throws SSLException {
		return sslContextBuilder.build();
	}
}
