package de.neokit.launcher.utils;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class DownloadUtilsTest {

    @TempDir
    Path tempDir;

    @Test
    void testUrlExists() {
        assertTrue(DownloadUtils.urlExists("https://example.com"));
        assertFalse(DownloadUtils.urlExists("https://example.com/nonexistent-page-404"));
    }

    @Test
    void downloadsFileAndVerifiesSha1() throws Exception {
        byte[] payload = "verified mod payload".getBytes(StandardCharsets.UTF_8);
        String sha1 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(payload));
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/mod.jar", exchange -> {
            exchange.sendResponseHeaders(200, payload.length);
            exchange.getResponseBody().write(payload);
            exchange.close();
        });
        server.start();
        try {
            Path destination = tempDir.resolve("mod.jar");
            Path downloaded = DownloadUtils.downloadFile(
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/mod.jar",
                    destination, null, sha1).get(10, TimeUnit.SECONDS);

            assertEquals(destination, downloaded);
            assertArrayEquals(payload, Files.readAllBytes(destination));
            assertFalse(Files.exists(destination.resolveSibling("mod.jar.part")));
        } finally {
            server.stop(0);
        }
    }
}