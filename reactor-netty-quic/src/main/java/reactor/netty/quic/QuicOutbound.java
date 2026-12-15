/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.quic;

import io.netty.channel.Channel;
import reactor.netty.NettyOutbound;

/**
 * An outbound-traffic API delegating to an underlying {@link Channel}.
 *
 * @author Violeta Georgieva
 */
public interface QuicOutbound extends NettyOutbound, QuicStreamInfo {
}
