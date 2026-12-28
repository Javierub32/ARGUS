package es.javierub.argus.indexing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TreeSitterNativeDirectoryResolverTest {

    @Test
    void usesConfiguredDirectoryWithoutAppendingTheDefaultPath(@TempDir Path temp) {
        Path custom = temp.resolve("Custom DLLs");
        var resolver = new TreeSitterNativeDirectoryResolver(custom.toString());

        assertEquals(custom, resolver.resolve());
    }

    @Test
    void normalizesRelativeOverridesToAbsolutePaths() {
        var resolver = new TreeSitterNativeDirectoryResolver("custom/../libraries");

        assertEquals(Path.of("libraries").toAbsolutePath(), resolver.resolve());
    }

    @Test
    void resolvesLibrariesUnderAnInstallationWithSpaces(@TempDir Path temp) {
        Path installation = temp.resolve("ARGUS Installation");

        assertEquals(installation.resolve("native/dist/windows-x64"),
                TreeSitterNativeDirectoryResolver.resolveFromInstallation(installation));
    }

    @Test
    void usesProjectDirectoryWhenRunningFromClassesWithoutAnOverride() {
        var resolver = new TreeSitterNativeDirectoryResolver("");

        assertEquals(Path.of("native/dist/windows-x64").toAbsolutePath(), resolver.resolve());
    }
}
