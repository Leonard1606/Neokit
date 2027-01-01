package de.neokit.launcher.mod;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class ModMetaReaderTest {

    @TempDir
    Path tmp;

    private Path makeJar(String name, String entryName, String content) throws Exception {
        Path jar = tmp.resolve(name);
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            JarEntry e = new JarEntry(entryName);
            out.putNextEntry(e);
            out.write(content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            out.closeEntry();
        }
        return jar;
    }

    @Test
    void readsFabricMeta() throws Exception {
        Path jar = makeJar("sodium.jar", "fabric.mod.json",
                "{\"schemaVersion\":1,\"id\":\"sodium\",\"version\":\"0.5.8\",\"name\":\"Sodium\"," +
                "\"description\":\"Fast rendering\",\"depends\":{\"fabricloader\":\">=0.14.0\",\"minecraft\":\"~1.20.1\",\"fabric-api\":\"*\"}}");
        ModMeta meta = ModMetaReader.readMeta(jar);
        assertNotNull(meta);
        assertEquals("sodium", meta.getModId());
        assertEquals("Sodium", meta.getName());
        assertEquals("0.5.8", meta.getVersion());
        assertEquals("fabric", meta.getPrimaryLoader());
        assertEquals("~1.20.1", meta.getMinecraftVersionRange());
        assertTrue(meta.getRequiredMods().contains("fabric-api"));
        assertFalse(meta.getRequiredMods().contains("fabricloader"));
        assertFalse(meta.getRequiredMods().contains("minecraft"));
    }

    @Test
    void readsForgeModsToml() throws Exception {
        String toml = "modLoader=\"javafml\"\nloaderVersion=\"[38,)\"\n\n" +
                "[[mods]]\nmodId=\"examplemod\"\nversion=\"1.0.0\"\ndisplayName=\"Example Mod\"\ndescription=\"A test mod\"\n\n" +
                "[[dependencies.examplemod]]\nmodId=\"minecraft\"\ntype=\"required\"\nversionRange=\"[1.20.1]\"\n\n" +
                "[[dependencies.examplemod]]\nmodId=\"cloth-config\"\ntype=\"required\"\nversionRange=\"[11,)\"\n\n" +
                "[[dependencies.examplemod]]\nmodId=\"badmod\"\ntype=\"incompatible\"";
        Path jar = makeJar("examplemod.jar", "META-INF/mods.toml", toml);
        ModMeta meta = ModMetaReader.readMeta(jar);
        assertNotNull(meta);
        assertEquals("examplemod", meta.getModId());
        assertEquals("Example Mod", meta.getName());
        assertEquals("1.0.0", meta.getVersion());
        assertEquals("forge", meta.getPrimaryLoader());
        assertEquals("[1.20.1]", meta.getMinecraftVersionRange());
        assertTrue(meta.getRequiredMods().contains("cloth-config"));
        assertTrue(meta.getIncompatibleWith().contains("badmod"));
    }

    @Test
    void readsQuiltMeta() throws Exception {
        Path jar = makeJar("qsl.jar", "quilt.mod.json",
                "{\"schema_version\":1,\"quilt_loader\":{\"id\":\"qsl\",\"version\":\"8.0.0\"," +
                "\"metadata\":{\"name\":\"QSL\"},\"depends\":{\"quilt_loader\":\"*\",\"minecraft\":\">=1.20.1\"}}}");
        ModMeta meta = ModMetaReader.readMeta(jar);
        assertNotNull(meta);
        assertEquals("qsl", meta.getModId());
        assertTrue(meta.getLoaders().contains("quilt"));
        assertEquals(">=1.20.1", meta.getMinecraftVersionRange());
    }

    @Test
    void rejectsNonMods() throws Exception {
        Path txt = tmp.resolve("notes.txt");
        Files.writeString(txt, "hello");
        assertNull(ModMetaReader.readMeta(txt));

        Path emptyJar = makeJar("empty.jar", "some/data.txt", "x");
        assertNull(ModMetaReader.readMeta(emptyJar));
    }

    @Test
    void detectsOptifineInstaller() throws Exception {
        Path jar = makeJar("optifine.jar", "optifine/Installer.class", "fake");
        ModMeta meta = ModMetaReader.readMeta(jar);
        assertNotNull(meta);
        assertTrue(meta.isOptifine());
        assertTrue(meta.isOptifineInstaller());
        assertTrue(meta.getLoaders().contains("optifine"));
    }

    @Test
    void readsFabricSideMetadata() throws Exception {
        Path jar = makeJar("side.jar", "fabric.mod.json",
                "{\"schemaVersion\":1,\"id\":\"side_mod\",\"version\":\"1.0.0\",\"name\":\"Side Mod\"," +
                "\"environment\":{\"client\":\"optional\",\"server\":\"unsupported\"}}");
        ModMeta meta = ModMetaReader.readMeta(jar);
        assertNotNull(meta);
        assertEquals("optional", meta.getClientSide());
        assertEquals("unsupported", meta.getServerSide());
    }

    @Test
    void readsForgeSideAndInlineTomlComment() throws Exception {
        String toml = "modLoader=\"javafml\" # loader comment\n" +
                "loaderVersion=\"[38,)\"\n\n" +
                "[[mods]]\n" +
                "modId=\"commentedmod\"\n" +
                "version=\"1.0.0\"\n" +
                "displayName=\"Commented \\\"Mod\\\"\"\n" +
                "description=\"A test # value\" # description comment\n" +
                "side=\"CLIENT\"\n";
        Path jar = makeJar("commented.jar", "META-INF/mods.toml", toml);
        ModMeta meta = ModMetaReader.readMeta(jar);
        assertNotNull(meta);
        assertEquals("Commented \"Mod\"", meta.getName());
        assertEquals("A test # value", meta.getDescription());
        assertEquals("required", meta.getClientSide());
        assertEquals("", meta.getServerSide());
    }

    @Test
    void versionRangeMatching() {
        assertTrue(ModMetaReader.isVersionInRange("1.20.1", "[1.20.1]"));
        assertFalse(ModMetaReader.isVersionInRange("1.20.2", "[1.20.1]"));
        assertTrue(ModMetaReader.isVersionInRange("1.20.4", "[1.20.1,1.21)"));
        assertFalse(ModMetaReader.isVersionInRange("1.21", "[1.20.1,1.21)"));
        assertTrue(ModMetaReader.isVersionInRange("1.20.1", "[1.20.1,1.21)"));
        assertTrue(ModMetaReader.isVersionInRange("1.21", "[1.20.1,)"));
        assertTrue(ModMetaReader.isVersionInRange("1.20.6", "~1.20.1"));
        assertFalse(ModMetaReader.isVersionInRange("1.19", "~1.20.1"));
        assertTrue(ModMetaReader.isVersionInRange("1.21", ">=1.20"));
        assertFalse(ModMetaReader.isVersionInRange("1.19", ">=1.20"));
        assertTrue(ModMetaReader.isVersionInRange("1.20.4", "*"));
        assertTrue(ModMetaReader.isVersionInRange("1.20.4", ""));
    }
}
