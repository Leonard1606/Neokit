package de.neokit.launcher.utils;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public class DownloadUtils {

    private static final String USER_AGENT = "NeoKitLauncher/1.0.0";

    private static final int MAX_RETRIES = 3;
    private static final int RETRY_DELAY_MS = 1000;
    private static final long STALL_TIMEOUT_MS = 90_000;
    private static final long DOWNLOAD_TIMEOUT_MINUTES = 20;

    @FunctionalInterface
    public interface DownloadProgress {
        boolean onProgress(long downloaded, long total);
    }

    public static CompletableFuture<Path> downloadFile(String url, Path destination) {
        return downloadFile(url, destination, null, null);
    }

    public static CompletableFuture<Path> downloadFile(String url, Path destination, DownloadProgress progress, String expectedSha1) {
        return CompletableFuture.supplyAsync(() -> {
            HttpClient httpClient = ShutdownManager.getInstance().getHttpClient();
            int attempt = 0;
            Exception lastException = null;

            while (attempt < MAX_RETRIES) {
                attempt++;
                Path tempPath = destination.resolveSibling(destination.getFileName() + ".part");
                try {
                    long existing = Files.exists(tempPath) ? Files.size(tempPath) : 0;

                    HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                            .uri(URI.create(url))
                            .header("User-Agent", USER_AGENT)
                            .timeout(Duration.ofSeconds(60))
                            .GET();
                    if (existing > 0) {
                        reqBuilder.header("Range", "bytes=" + existing + "-");
                    }
                    HttpRequest request = reqBuilder.build();

                    HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
                    int status = response.statusCode();

                    if (status == 404) {
                        throw new FileNotFoundException("File not found (404): " + url);
                    }
                    if (status == 416) {
                        NeoKitLogger.warning("Server rejected resume range, restarting download: " + url);
                        Files.deleteIfExists(tempPath);
                        existing = 0;
                        throw new IOException("HTTP 416 (range not satisfiable): " + url);
                    }
                    if (status != 200 && status != 206) {
                        throw new IOException("HTTP " + status + ": " + url);
                    }

                    Files.createDirectories(destination.getParent());
                    boolean resume = status == 206 && existing > 0;
                    long total = response.headers().firstValueAsLong("Content-Length").orElse(0) + (resume ? existing : 0);
                    long downloaded = existing;

                    try (InputStream in = response.body();
                         OutputStream out = Files.newOutputStream(tempPath,
                                 resume ? StandardOpenOption.APPEND : StandardOpenOption.CREATE)) {
                        byte[] buffer = new byte[8192];
                        final AtomicLong lastProgress = new AtomicLong(System.currentTimeMillis());
                        final AtomicReference<ScheduledFuture<?>> watchdog = new AtomicReference<>();
                        Runnable stallTask = () -> {
                            if (System.currentTimeMillis() - lastProgress.get() >= STALL_TIMEOUT_MS) {
                                NeoKitLogger.warning("Download stalled, aborting: " + url);
                                try {
                                    in.close();
                                } catch (Exception ignored) {
                                }
                            }
                        };
                        watchdog.set(ShutdownManager.getInstance().getScheduler()
                                .schedule(stallTask, STALL_TIMEOUT_MS, TimeUnit.MILLISECONDS));
                        int read;
                        while ((read = in.read(buffer)) != -1) {
                            out.write(buffer, 0, read);
                            downloaded += read;
                            lastProgress.set(System.currentTimeMillis());
                            if (progress != null && !progress.onProgress(downloaded, total)) {
                                out.flush();
                                NeoKitLogger.info("Download cancelled: " + url);
                                return null;
                            }
                            ScheduledFuture<?> prev = watchdog.getAndSet(ShutdownManager.getInstance().getScheduler()
                                    .schedule(stallTask, STALL_TIMEOUT_MS, TimeUnit.MILLISECONDS));
                            if (prev != null) prev.cancel(false);
                        }
                        ScheduledFuture<?> last = watchdog.getAndSet(null);
                        if (last != null) last.cancel(false);
                    }

                    if (expectedSha1 != null && !expectedSha1.isEmpty()) {
                        String actual = sha1(tempPath);
                        if (actual == null || !expectedSha1.equalsIgnoreCase(actual)) {
                            Files.deleteIfExists(tempPath);
                            throw new IOException("SHA-1 mismatch for " + destination.getFileName()
                                    + ": expected " + expectedSha1 + " got " + actual);
                        }
                        NeoKitLogger.info("SHA-1 verified for " + destination.getFileName());
                    }

                    Files.move(tempPath, destination, StandardCopyOption.REPLACE_EXISTING);
                    NeoKitLogger.info("Downloaded: " + url + " -> " + destination);
                    return destination;
                } catch (FileNotFoundException e) {
                    NeoKitLogger.warning("Download skipped (not found): " + url);
                    throw new RuntimeException("File not found: " + url, e);
                } catch (Exception e) {
                    lastException = e;
                    NeoKitLogger.warning("Download attempt " + attempt + "/" + MAX_RETRIES + " failed: " + url + " - " + e.getMessage());

                    if (attempt < MAX_RETRIES) {
                        try {
                            Thread.sleep(RETRY_DELAY_MS * attempt);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException("Download interrupted", ie);
                        }
                    }
                }
            }

            throw new RuntimeException("Download failed after " + MAX_RETRIES + " attempts: " + url, lastException);
        }).orTimeout(DOWNLOAD_TIMEOUT_MINUTES, TimeUnit.MINUTES);
    }

    public static CompletableFuture<String> downloadString(String url) {
        return CompletableFuture.supplyAsync(() -> {
            HttpClient httpClient = ShutdownManager.getInstance().getHttpClient();
            int attempt = 0;
            Exception lastException = null;

            while (attempt < MAX_RETRIES) {
                attempt++;
                try {
                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(url))
                            .header("User-Agent", USER_AGENT)
                            .timeout(Duration.ofSeconds(30))
                            .GET()
                            .build();

                    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                    if (response.statusCode() == 200) {
                        return response.body();
                    } else if (response.statusCode() == 404) {
                        throw new FileNotFoundException("Resource not found (404): " + url);
                    } else {
                        throw new IOException("HTTP " + response.statusCode() + ": " + url);
                    }
                } catch (FileNotFoundException e) {
                    NeoKitLogger.warning("Download skipped (not found): " + url);
                    throw new RuntimeException("File not found: " + url, e);
                } catch (Exception e) {
                    lastException = e;
                    NeoKitLogger.warning("Download attempt " + attempt + "/" + MAX_RETRIES + " failed: " + url + " - " + e.getMessage());

                    if (attempt < MAX_RETRIES) {
                        try {
                            Thread.sleep(RETRY_DELAY_MS * attempt);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException("Download interrupted", ie);
                        }
                    }
                }
            }

            throw new RuntimeException("Download failed after " + MAX_RETRIES + " attempts: " + url, lastException);
        });
    }

    public static boolean urlExists(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", USER_AGENT)
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .timeout(Duration.ofSeconds(10))
                    .build();

            HttpResponse<Void> response = ShutdownManager.getInstance().getHttpClient()
                    .send(request, HttpResponse.BodyHandlers.discarding());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    public static String sha1(Path file) {
        return digest(file, "SHA-1");
    }

    public static String sha256(Path file) {
        return digest(file, "SHA-256");
    }

    public static String sha512(Path file) {
        return digest(file, "SHA-512");
    }

    public static String digest(Path file, String algorithm) {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest md = MessageDigest.getInstance(algorithm);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                md.update(buffer, 0, read);
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
