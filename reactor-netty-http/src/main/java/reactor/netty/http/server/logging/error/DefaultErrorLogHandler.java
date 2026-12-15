/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging.error;

import io.netty.channel.ChannelHandlerContext;
import org.jspecify.annotations.Nullable;
import reactor.netty.channel.ChannelOperations;
import reactor.netty.http.server.HttpServerInfos;

import java.net.SocketAddress;
import java.util.function.Function;

/**
 * Handler for logging errors that occur in the HTTP Server.
 *
 * @author raccoonback
 * @since 1.2.6
 */
public final class DefaultErrorLogHandler extends BaseErrorLogHandler {

	@SuppressWarnings("NullAway")
	// Deliberately suppress "NullAway"
	// This is a lazy initialization
	private DefaultErrorLogArgProvider errorLogArgProvider;

	public DefaultErrorLogHandler(@Nullable Function<ErrorLogArgProvider, @Nullable ErrorLog> errorLog) {
		super(errorLog);
	}

	@Override
	public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
		ErrorLog log;

		if (errorLogArgProvider == null) {
			ChannelOperations<?, ?> ops = ChannelOperations.get(ctx.channel());
			SocketAddress remoteAddress = ops instanceof HttpServerInfos ?
					((HttpServerInfos) ops).connectionRemoteAddress() :
					ctx.channel().remoteAddress();
			errorLogArgProvider = new DefaultErrorLogArgProvider(remoteAddress);
		}
		else {
			errorLogArgProvider.clear();
		}

		errorLogArgProvider.applyConnectionInfo(ctx.channel());
		errorLogArgProvider.applyThrowable(cause);

		log = errorLog.apply(errorLogArgProvider);
		if (log != null) {
			log.log();
		}

		ctx.fireExceptionCaught(cause);
	}

	@Override
	public void userEventTriggered(ChannelHandlerContext ctx, Object evt) {
		if (evt instanceof DefaultErrorLogEvent) {
			exceptionCaught(ctx, ((DefaultErrorLogEvent) evt).cause());
		}

		ctx.fireUserEventTriggered(evt);
	}
}
