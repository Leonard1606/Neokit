package de.neokit.launcher.mod;

import de.neokit.launcher.service.InstallerCallbacks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class ModPipelineCancellationTest {

    @TempDir
    Path tmp;

    @Test
    void cancellationDuringCopyDoesNotLeavePartialModFile() throws Exception {
        Path source = tmp.resolve("sample.jar");
        byte[] payload = new byte[128 * 1024];
        new Random(1).nextBytes(payload);
        Files.write(source, payload);
        Path target = tmp.resolve("mods/sample.jar");
        Files.createDirectories(target.getParent());
        AtomicBoolean cancelled = new AtomicBoolean();
        InstallerCallbacks callbacks = new InstallerCallbacks() {
            @Override public boolean isCancelled() { return cancelled.get(); }
            @Override public void onStart(String status) {}
            @Override public boolean onProgress(long completed, long total, String status) {
                cancelled.set(true);
                return false;
            }
        };

        assertThrows(CancellationException.class,
                () -> ModPipeline.copyToTarget(source, target, callbacks));
        assertFalse(Files.exists(target));
        assertFalse(Files.exists(target.resolveSibling("sample.jar.part")));
    }
}
