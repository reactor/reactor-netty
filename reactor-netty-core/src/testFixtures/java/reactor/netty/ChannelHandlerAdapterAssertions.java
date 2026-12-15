/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty;

import io.netty.channel.ChannelHandlerAdapter;
import org.reflections.Reflections;
import org.reflections.util.ConfigurationBuilder;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.reflections.scanners.Scanners.SubTypes;

/**
 * Verifies that all {@link ChannelHandlerAdapter} subclasses in the given package
 * explicitly override {@code isSharable()} so that the default reflection-based
 * annotation check in {@link ChannelHandlerAdapter#isSharable()} is never used.
 */
public final class ChannelHandlerAdapterAssertions {

	public static void assertIsSharableOverridden(String packageName) {
		Reflections reflections = new Reflections(
				new ConfigurationBuilder()
						.forPackage(packageName)
						.filterInputsBy(s -> !s.contains("Test")));

		Set<Class<?>> classes =
				reflections.get(SubTypes.of(ChannelHandlerAdapter.class).asClass())
						.stream()
						.filter(aClass -> aClass.getName().startsWith(packageName))
						.collect(Collectors.toSet());

		Set<Class<?>> failures = classes.stream()
				.filter(clazz -> !declaresIsSharable(clazz))
				.collect(Collectors.toSet());

		assertThat(failures)
				.as("ChannelHandlerAdapter subclasses that do not override isSharable()")
				.isEmpty();
	}

	@SuppressWarnings("ReturnValueIgnored")
	static boolean declaresIsSharable(Class<?> clazz) {
		Class<?> current = clazz;
		try {
			while (current != null && current != ChannelHandlerAdapter.class && current != Object.class) {
				try {
					// Suppressing "ReturnValueIgnored" is deliberate
					current.getDeclaredMethod("isSharable");
					return true;
				}
				catch (NoSuchMethodException e) {
					current = current.getSuperclass();
				}
			}
		}
		catch (NoClassDefFoundError e) {
			// Class hierarchy references a type not on this module's classpath (e.g. QuicStreamChannel).
			// Skip — the owning module's test will cover it.
			return true;
		}
		return false;
	}

	private ChannelHandlerAdapterAssertions() {
	}
}
