package es.javierub.argus.indexing;

import io.github.treesitter.jtreesitter.Language;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.lang.foreign.SymbolLookup;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class TreeSitterNativeLibraryLoader {
    private final TreeSitterNativeDirectoryResolver treeSitterNativeDirectoryResolver;

    // We use a ConcurrentHashMap to prevent multiple reads or writes on the loader
    private final Map<String, Language> languages = new ConcurrentHashMap<>();

    private boolean coreLoaded = false;

    public Language load(TreeSitterLanguageConfig definition) {
        // We only load the core or a new language if it isn't loaded already
        ensureCoreLoaded();

        return languages.computeIfAbsent(definition.languageId(),_ -> loadLanguage(definition));
    }

    private Language loadLanguage(TreeSitterLanguageConfig definition) {
        Path grammarLibrary = resolveLibrary(definition.libraryName());

        SymbolLookup symbols = SymbolLookup.libraryLookup(grammarLibrary.toString(), Arena.global());

        Language language = Language.load(symbols, definition.symbolName());

        if (language.getAbiVersion() != definition.abiVersion()) {
            throw new IllegalStateException(
                    "Incompatible Tree-sitter ABI. Expected: "
                            + definition.abiVersion()
                            + ", actual: "
                            + language.getAbiVersion()
            );
        }

        return language;
    }

    private synchronized void ensureCoreLoaded() {
        if (coreLoaded) {
            return;
        }

        Path coreLibrary = resolveLibrary("tree-sitter");

        System.load(coreLibrary.toString());

        coreLoaded = true;
    }

    private Path resolveLibrary(String libraryName) {
        Path library = treeSitterNativeDirectoryResolver.resolve().resolve(System.mapLibraryName(libraryName));

        if (!Files.isRegularFile(library)) {
            throw new IllegalStateException("Tree-sitter native library not found: " + library);
        }

        log.debug("Tree-sitter native library found: {}", library);

        return library;
    }
}