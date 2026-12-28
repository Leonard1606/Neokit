package de.neokit.launcher.launcher_core;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class JavaRuntimePermissionsTest {

    @TempDir
    Path tempDir;

    @Test
    void marksRuntimeBinFilesExecutable() throws Exception {
        Assumptions.assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
        Path java = Files.createDirectories(tempDir.resolve("jdk/bin")).resolve("java");
        Files.writeString(java, "test");
        Files.setPosixFilePermissions(java, Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));

        JavaRuntimeManager.makeRuntimeExecutablesRunnable(tempDir);

        assertTrue(Files.isExecutable(java));
    }
}
