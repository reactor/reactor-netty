/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.BindException;
import java.net.InetSocketAddress;

import static org.assertj.core.api.Assertions.assertThat;

class ChannelBindExceptionTest {

	@Test
	void testFailBindExceptionCause() {

		Exception cause = new UnsupportedOperationException();
		ChannelBindException ex = ChannelBindException.fail(new InetSocketAddress("test", 4956), cause);
		assertThat(ex.getCause()).isEqualTo(cause);
		assertThat(ex.localHost()).isEqualTo("test");
		assertThat(ex.localPort()).isEqualTo(4956);

		cause = new BindException("Address already in use");
		ex = ChannelBindException.fail(new InetSocketAddress("test", 4956), cause);
		assertThat(ex.getCause()).isEqualTo(cause);
		assertThat(ex.localHost()).isEqualTo("test");
		assertThat(ex.localPort()).isEqualTo(4956);

		// Not possible to mock io.netty.channel.unix.Errors.NativeIoException or create a new instance because of Jni errors
		// java.lang.UnsatisfiedLinkError: 'int io.netty.channel.unix.ErrorsStaticallyReferencedJniMethods.errnoENOENT()'
		cause = new IOException("bind(..) failed: Address already in use");
		ex = ChannelBindException.fail(new InetSocketAddress("test", 4956), cause);
		assertThat(ex.getCause()).isEqualTo(cause);
		assertThat(ex.localHost()).isEqualTo("test");
		assertThat(ex.localPort()).isEqualTo(4956);

		// Issue-1668
		cause = new IOException("bind(..) failed: Die Adresse wird bereits verwendet");
		ex = ChannelBindException.fail(new InetSocketAddress("test", 4956), cause);
		assertThat(ex.getCause()).isEqualTo(cause);
		assertThat(ex.localHost()).isEqualTo("test");
		assertThat(ex.localPort()).isEqualTo(4956);


	}


}
