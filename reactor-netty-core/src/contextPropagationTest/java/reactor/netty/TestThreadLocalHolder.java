/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty;

final class TestThreadLocalHolder {

	static final ThreadLocal<String> holder = new ThreadLocal<>();

	static void reset() {
		holder.remove();
	}

	static String value() {
		return holder.get();
	}

	static void value(String value) {
		holder.set(value);
	}
}
