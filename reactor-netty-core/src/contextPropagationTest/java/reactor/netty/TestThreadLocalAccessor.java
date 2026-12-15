/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty;

import io.micrometer.context.ThreadLocalAccessor;

final class TestThreadLocalAccessor implements ThreadLocalAccessor<String> {

	static final String KEY = "testContextPropagation";

	@Override
	public Object key() {
		return KEY;
	}

	@Override
	public String getValue() {
		return TestThreadLocalHolder.value();
	}

	@Override
	public void setValue(String value) {
		TestThreadLocalHolder.value(value);
	}

	@Override
	public void reset() {
		TestThreadLocalHolder.reset();
	}
}
