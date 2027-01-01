package de.neokit.launcher.loader;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoaderCompatibilityTest {

    @Test
    void parsesFabricAndQuiltGameVersionCatalogs() throws IOException {
        String catalog = """
                [
                  {"version":"1.21.1","stable":true},
                  {"version":"1.20.1","stable":true}
                ]
                """;

        assertEquals(Set.of("1.21.1", "1.20.1"),
                LoaderManager.parseSupportedMinecraftVersions(LoaderType.FABRIC, catalog));
        assertEquals(Set.of("1.21.1", "1.20.1"),
                LoaderManager.parseSupportedMinecraftVersions(LoaderType.QUILT, catalog));
    }

    @Test
    void parsesForgeMinecraftVersionsFromMavenMetadata() throws IOException {
        String metadata = """
                <metadata>
                  <versioning><versions>
                    <version>1.20.1-47.4.0</version>
                    <version>1.21.1-52.0.5</version>
                    <version>1.7.10-10.13.4.1614-1.7.10</version>
                    <version>1.20-pre1-50.0.0</version>
                  </versions></versioning>
                </metadata>
                """;

        assertEquals(Set.of("1.20.1", "1.21.1", "1.7.10", "1.20-pre1"),
                LoaderManager.parseSupportedMinecraftVersions(LoaderType.FORGE, metadata));
    }

    @Test
    void rejectsEmptyLoaderCatalog() {
        assertThrows(IOException.class,
                () -> LoaderManager.parseSupportedMinecraftVersions(LoaderType.FABRIC, "[]"));
    }
}
