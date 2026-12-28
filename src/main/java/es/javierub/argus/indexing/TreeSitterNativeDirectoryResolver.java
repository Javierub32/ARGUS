package es.javierub.argus.indexing;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.system.ApplicationHome;
import org.springframework.core.NativeDetector;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.Path;

@Component
public class TreeSitterNativeDirectoryResolver {

    private static final Path DEFAULT_NATIVE_DIRECTORY = Path.of("native", "dist", "windows-x64");

    private final String configuredDirectory;

    public TreeSitterNativeDirectoryResolver(@Value("${app.tree-sitter.native-dir:}") String configuredDirectory) {
        this.configuredDirectory = configuredDirectory;
    }

    public Path resolve() {
        // If we configured a custom route for the DLL files, we use it
        if (configuredDirectory != null && !configuredDirectory.isBlank()) {
            return Path.of(configuredDirectory).toAbsolutePath().normalize();
        }

        // If we are using the normal .exe, we use the route from the .exe
        if (NativeDetector.inNativeImage()) {
            return resolveFromExecutable();
        }

        // If we are running the project in IntelliJ, we use the relative route from the project.
        return resolveFromApplication();
    }

    // Returns the path of the .exe
    private Path resolveFromExecutable() {
        Path executable = ProcessHandle.current().info().command().map(Path::of)
                .orElseThrow(() -> new IllegalStateException(
                        "Could not determine ARGUS executable location"
                ));

        return resolveFromInstallation(executable.toAbsolutePath().getParent());
    }

    // Returns the folder where the project is running
    private Path resolveFromApplication() {
        ApplicationHome applicationHome = new ApplicationHome(TreeSitterNativeDirectoryResolver.class);

        File source = applicationHome.getSource();

        // If we run it from a .jar, the DLL file are in the folder of the .jar
        if (source != null && source.isFile() && source.getName().endsWith(".jar")) {
            return resolveFromInstallation(source.toPath().toAbsolutePath().getParent());
        }

        // If we run it from IntelliJ, the DLL file are in the project folder
        return resolveFromInstallation(Path.of(""));
    }

    static Path resolveFromInstallation(Path installationDirectory) {
        return installationDirectory.resolve(DEFAULT_NATIVE_DIRECTORY).toAbsolutePath().normalize();
    }
}