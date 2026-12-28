package es.javierub.argus.indexing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreeSitterNativeLibraryLoaderTest {

    private final TreeSitterLanguageConfig java = new TreeSitterLanguageConfigs()
            .findByPath("Demo.java").orElseThrow();

    @Test
    void reportsFullPathOfMissingRuntime(@TempDir Path temp) {
        var resolver = new TreeSitterNativeDirectoryResolver(temp.toString());
        var loader = new TreeSitterNativeLibraryLoader(resolver);

        var error = assertThrows(IllegalStateException.class, () -> loader.load(java));

        assertTrue(error.getMessage().contains(temp.resolve("tree-sitter.dll").toString()));
    }

    @Test
    void reportsFullPathOfMissingGrammar() {
        var resolver = new TreeSitterNativeDirectoryResolver("");
        var loader = new TreeSitterNativeLibraryLoader(resolver);
        var missing = new TreeSitterLanguageConfig(
                java.languageId(), "tree-sitter-missing", java.symbolName(),
                java.extensions(), java.chunkNodeTypes(), java.grammarVersion(), java.abiVersion()
        );

        var error = assertThrows(IllegalStateException.class, () -> loader.load(missing));

        Path expected = resolver.resolve().resolve("tree-sitter-missing.dll");
        assertTrue(error.getMessage().contains(expected.toString()));
    }

    @Test
    void loadsAndCachesTheConfiguredJavaGrammar() {
        var loader = new TreeSitterNativeLibraryLoader(new TreeSitterNativeDirectoryResolver(""));

        var language = loader.load(java);

        assertEquals(java.abiVersion(), language.getAbiVersion());
        assertSame(language, loader.load(java));
    }
}
