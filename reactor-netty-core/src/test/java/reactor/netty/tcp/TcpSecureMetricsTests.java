/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.tcp;

import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.SslProvider;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import io.netty.pkitesting.CertificateBuilder;
import io.netty.pkitesting.X509Bundle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import reactor.core.publisher.Mono;

import javax.net.ssl.SSLException;
import java.net.InetSocketAddress;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static reactor.netty.Metrics.NA;
import static reactor.netty.Metrics.PROXY_ADDRESS;
import static reactor.netty.Metrics.REMOTE_ADDRESS;
import static reactor.netty.Metrics.STATUS;
import static reactor.netty.Metrics.URI;
import static reactor.netty.micrometer.CounterAssert.assertCounter;
import static reactor.netty.micrometer.DistributionSummaryAssert.assertDistributionSummary;
import static reactor.netty.micrometer.TimerAssert.assertTimer;

/**
 * This test class verifies TCP metrics functionality.
 *
 * @author Violeta Georgieva
 */
class TcpSecureMetricsTests extends TcpMetricsTests {

	static X509Bundle ssc;

	@BeforeAll
	static void createSelfSignedCertificate() throws Exception {
		ssc = new CertificateBuilder().subject("CN=localhost").setIsCertificateAuthority(true).buildSelfSigned();
	}

	@Override
	protected TcpServer customizeServerOptions(TcpServer tcpServer) {
		try {
			SslContext ctx = SslContextBuilder.forServer(ssc.toTempCertChainPem(), ssc.toTempPrivateKeyPem())
			                                  .sslProvider(SslProvider.JDK)
			                                  .build();
			return tcpServer.secure(ssl -> ssl.sslContext(ctx)).wiretap(true);
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	@Override
	protected TcpClient customizeClientOptions(TcpClient tcpClient) {
		try {
			SslContext ctx = SslContextBuilder.forClient()
			                                  .trustManager(InsecureTrustManagerFactory.INSTANCE)
			                                  .sslProvider(SslProvider.JDK)
			                                  .build();
			return tcpClient.secure(ssl -> ssl.sslContext(ctx)).wiretap(true);
		}
		catch (SSLException e) {
			throw new RuntimeException(e);
		}
	}

	@Override
	protected void checkTlsTimer(String name, String[] tags, boolean exists) {
		if (exists) {
			assertTimer(registry, name, tags)
					.hasCountEqualTo(1)
					.hasTotalTimeGreaterThanOrEqualTo(0);
		}
		else {
			assertTimer(registry, name, tags).isNull();
		}
	}

	@Test
	void testFailedTlsHandshake() throws Exception {
		disposableServer = tcpServer.bindNow();

		connection = tcpClient.noSSL()
		                      .connectNow();

		connection.outbound()
		          .sendString(Mono.just("hello"))
		          .neverComplete()
		          .subscribe();

		CountDownLatch latch = new CountDownLatch(1);
		connection.inbound()
		          .receive()
		          .asString()
		          .subscribe(null, null, latch::countDown);

		assertThat(latch.await(30, TimeUnit.SECONDS)).as("latch await").isTrue();

		checkExpectationsNegative();
	}

	private void checkExpectationsNegative() {
		InetSocketAddress ca = (InetSocketAddress) connection.channel().localAddress();
		String clientAddress = ca.getHostString() + ":" + ca.getPort();
		String[] timerTags = new String[] {REMOTE_ADDRESS, clientAddress, STATUS, "ERROR"};
		String[] summaryTags = new String[] {REMOTE_ADDRESS, clientAddress, URI, "tcp"};

		checkTlsTimer(SERVER_TLS_HANDSHAKE_TIME, timerTags, true);
		assertDistributionSummary(registry, SERVER_DATA_SENT, summaryTags).isNull();
		assertDistributionSummary(registry, SERVER_DATA_RECEIVED, summaryTags).isNull();
		assertCounter(registry, SERVER_ERRORS, summaryTags).hasCountGreaterThanOrEqualTo(1);

		InetSocketAddress sa = (InetSocketAddress) disposableServer.channel().localAddress();
		String serverAddress = sa.getHostString() + ":" + sa.getPort();
		timerTags = new String[] {REMOTE_ADDRESS, serverAddress, PROXY_ADDRESS, NA, STATUS, "SUCCESS"};
		summaryTags = new String[] {REMOTE_ADDRESS, serverAddress, PROXY_ADDRESS, NA, URI, "tcp"};

		assertTimer(registry, CLIENT_CONNECT_TIME, timerTags)
				.hasCountEqualTo(1)
				.hasTotalTimeGreaterThanOrEqualTo(0);
		assertDistributionSummary(registry, CLIENT_DATA_SENT, summaryTags)
				.hasCountEqualTo(1)
				.hasTotalAmountGreaterThanOrEqualTo(5);
		assertDistributionSummary(registry, CLIENT_DATA_RECEIVED, summaryTags).isNull();
		assertCounter(registry, CLIENT_ERRORS, summaryTags).isNull();
	}
}
