/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.http.server;

import io.netty.handler.codec.http.cookie.Cookie;
import reactor.netty.http.HttpInfos;

import java.util.List;
import java.util.Map;

/**
 * An Http Reactive Channel with several accessors related to HTTP flow: headers, params,
 * URI, method, websocket...
 *
 * @author Violeta Georgieva
 * @since 1.0.8
 */
public interface HttpServerInfos extends HttpInfos, ConnectionInformation {

	/**
	 * Returns resolved HTTP cookies. As opposed to {@link #cookies()}, this
	 * returns all cookies, even if they have the same name.
	 *
	 * @return Resolved HTTP cookies
	 */
	Map<CharSequence, List<Cookie>> allCookies();
}
