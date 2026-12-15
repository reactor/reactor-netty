/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty.examples.documentation.http.client.authentication.spnego;

// tag::snippet-application[]
import io.netty.handler.codec.http.HttpHeaderNames;
import org.ietf.jgss.GSSContext;
import org.ietf.jgss.GSSException;
import org.ietf.jgss.GSSManager;
import org.ietf.jgss.GSSName;
import org.ietf.jgss.Oid;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.net.InetSocketAddress;
import java.util.Base64;

public class Application {

	public static void main(String[] args) {
		HttpClient client =
				HttpClient.create()
				          // This is a simplified example demonstrating how the HTTP authentication API
				          // can be used for SPNEGO/Kerberos.
				          .httpAuthenticationWhen(
				              (req, res) -> res.status().code() == 401 && // <1>
				                            res.responseHeaders().contains("WWW-Authenticate", "Negotiate", true),
				              (req, addr) -> { // <2>
				                  try {
				                      GSSManager manager = GSSManager.getInstance();
				                      String hostName = ((InetSocketAddress) addr).getHostString();
				                      String serviceName = "HTTP@" + hostName;
				                      GSSName serverName = manager.createName(serviceName, GSSName.NT_HOSTBASED_SERVICE);

				                      Oid krb5Mechanism = new Oid("1.2.840.113554.1.2.2");
				                      GSSContext context = manager.createContext(
				                          serverName, krb5Mechanism, null, GSSContext.DEFAULT_LIFETIME);

				                      byte[] token = context.initSecContext(new byte[0], 0, 0);
				                      String encodedToken = Base64.getEncoder().encodeToString(token);

				                      req.header(HttpHeaderNames.AUTHORIZATION, "Negotiate " + encodedToken);

				                      context.dispose();
				                  }
				                  catch (GSSException e) {
				                      return Mono.error(new RuntimeException(
				                          "Failed to generate SPNEGO token", e));
				                  }
				                  return Mono.empty();
				              },
				              2 // <3>
				          );

		client.get()
		      .uri("https://example.com/")
		      .response()
		      .block();
	}
}
// end::snippet-application[]