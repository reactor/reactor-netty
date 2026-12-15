/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.quic.server.settings;

// tag::snippet-application[]
import reactor.netty.Connection;
import reactor.netty.quic.QuicServer;

public class Application {

	public static void main(String[] args) {
		Connection server =
				QuicServer.create()
				          .initialSettings(spec ->                           //<1>
				              spec.maxData(10000000)                         //<2>
				                  .maxStreamDataBidirectionalLocal(1000000)  //<3>
				                  .maxStreamDataBidirectionalRemote(1000000) //<4>
				                  .maxStreamDataUnidirectional(1000000)      //<5>
				                  .maxStreamsBidirectional(100)              //<6>
				                  .maxStreamsUnidirectional(100))            //<7>
				          .bindNow();

		server.onDispose()
		      .block();
	}
}
// end::snippet-application[]