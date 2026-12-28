package de.neokit.launcher.utils;

import de.neokit.launcher.config.ConfigManager;

import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.SocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public class ShutdownManager {

    private static final ShutdownManager INSTANCE = new ShutdownManager();
    private volatile HttpClient httpClient;
    private final ExecutorService executorService;
    private final ScheduledExecutorService scheduler;

    private ShutdownManager() {
        this.httpClient = buildHttpClient();

        this.executorService = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "neokit-pool-" + System.nanoTime());
            t.setDaemon(true);
            return t;
        });

        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "neokit-scheduler");
            t.setDaemon(true);
            return t;
        });

        Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown, "neokit-shutdown-hook"));
    }

    public static ShutdownManager getInstance() {
        return INSTANCE;
    }

    public HttpClient getHttpClient() {
        return httpClient;
    }

    public void reconfigureProxy() {
        httpClient = buildHttpClient();
        NeoKitLogger.info("Reconfigured HTTP client for proxy settings");
    }

    private static HttpClient buildHttpClient() {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL);
        ProxySelector selector = buildProxySelector();
        if (selector != null) {
            builder.proxy(selector);
        }
        return builder.build();
    }

    private static ProxySelector buildProxySelector() {
        try {
            if (!ConfigManager.isProxyEnabled()) return null;
            String host = ConfigManager.getProxyHost();
            if (host == null || host.isEmpty()) return null;
            int port = ConfigManager.getProxyPort();
            InetSocketAddress addr = new InetSocketAddress(host, port);
            return new ProxySelector() {
            @Override
            public List<Proxy> select(URI uri) {
                String h = uri != null ? uri.getHost() : null;
                if (h == null || "localhost".equalsIgnoreCase(h) || "127.0.0.1".equals(h) || "::1".equals(h)) {
                    return List.of(Proxy.NO_PROXY);
                }
                return List.of(new Proxy(Proxy.Type.HTTP, addr));
            }

            @Override
            public void connectFailed(URI uri, SocketAddress sa, java.io.IOException ioe) {
                NeoKitLogger.warning("Proxy connection failed for " + uri + ": " + ioe.getMessage());
            }
        };
        } catch (Exception e) {
            return null;
        }
    }

    public ExecutorService getExecutorService() {
        return executorService;
    }

    public ScheduledExecutorService getScheduler() {
        return scheduler;
    }

    public void shutdown() {
        NeoKitLogger.info("Shutting down NeoKit Launcher resources...");
        scheduler.shutdownNow();
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        NeoKitLogger.info("Shutdown complete");
    }
}