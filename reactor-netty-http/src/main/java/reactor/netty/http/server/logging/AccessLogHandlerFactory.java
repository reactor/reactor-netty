/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server.logging;

import io.netty.channel.ChannelHandler;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

/**
 * Use to create an access-log handler.
 *
 * @author limaoning
 */
public enum AccessLogHandlerFactory {

	/**
	 * HTTP/1.1.
	 */
	H1,
	/**
	 * HTTP/2.0.
	 */
	H2,
	/**
	 * HTTP/3.0.
	 */
	H3;

	/**
	 * Create an access log handler, {@link AccessLogHandlerH1} or {@link AccessLogHandlerH2}.
	 *
	 * @param accessLog apply an {@link AccessLog} by an {@link AccessLogArgProvider}
	 * @return the access log handler
	 */
	public ChannelHandler create(@Nullable Function<AccessLogArgProvider, @Nullable AccessLog> accessLog) {
		switch (this) {
			case H3:
				return new AccessLogHandlerH3(accessLog);
			case H2:
				return new AccessLogHandlerH2(accessLog);
			case H1:
			default:
				return new AccessLogHandlerH1(accessLog);
		}
	}

}
