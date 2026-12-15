/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */
package reactor.netty;

import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.Paths;

import static java.util.Collections.emptyMap;

/**
 * A helper class to access the content of a shaded JAR.
 */
class AbstractJarFileTest {

	static final Path jarFilePath;
	static final Path root;

	static {
		try {
			jarFilePath = Paths.get(System.getProperty("jarFile"));
			URI jarFileUri = new URI("jar", jarFilePath.toUri().toString(), null);
			FileSystem fileSystem = FileSystems.newFileSystem(jarFileUri, emptyMap());
			root = fileSystem.getPath("/");
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

}