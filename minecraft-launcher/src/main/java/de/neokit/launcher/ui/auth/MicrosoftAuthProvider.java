package de.neokit.launcher.ui.auth;

import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.service.MicrosoftAuthService;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.ShutdownManager;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

public class MicrosoftAuthProvider {

    private static final MicrosoftAuthService authService = ServiceRegistry.getInstance().get(MicrosoftAuthService.class);

    public static class DeviceCodeResult {
        public final String userCode;
        public final String verificationUri;
        public final String deviceCode;
        public final int expiresIn;
        public final int interval;

        public DeviceCodeResult(String userCode, String verificationUri, String deviceCode, int expiresIn, int interval) {
            this.userCode = userCode; this.verificationUri = verificationUri; this.deviceCode = deviceCode;
            this.expiresIn = expiresIn; this.interval = interval;
        }

        static DeviceCodeResult from(MicrosoftAuthService.DeviceCodeResult svc) {
            return new DeviceCodeResult(svc.userCode, svc.verificationUri, svc.deviceCode, svc.expiresIn, svc.interval);
        }
    }

    public static class AuthResult {
        public final boolean success;
        public final String username;
        public final String uuid;
        public final String mcAccessToken;
        public final String refreshToken;
        public final String error;

        public AuthResult(boolean success, String username, String uuid, String mcAccessToken,
                          String refreshToken, String error) {
            this.success = success; this.username = username; this.uuid = uuid;
            this.mcAccessToken = mcAccessToken;
            this.refreshToken = refreshToken; this.error = error;
        }

        static AuthResult from(MicrosoftAuthService.AuthResult svc) {
            return new AuthResult(svc.success, svc.username, svc.uuid, svc.mcAccessToken, svc.refreshToken, svc.error);
        }
    }

    public static DeviceCodeResult requestDeviceCode() throws IOException, InterruptedException {
        return DeviceCodeResult.from(authService.requestDeviceCode());
    }

    public static void openBrowser(String url) {
        authService.openBrowser(url);
    }

    public static CompletableFuture<AuthResult> startDeviceCodeFlow(Callback callback) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                MicrosoftAuthService.DeviceCodeResult svcResult = authService.requestDeviceCode();
                return executeWithCode(svcResult, callback);
            } catch (Exception e) {
                NeoKitLogger.error("Failed to start Microsoft login", e);
                return new AuthResult(false, null, null, null, null, e.getMessage());
            }
        }, ShutdownManager.getInstance().getExecutorService());
    }

    public static CompletableFuture<AuthResult> startDeviceCodeFlow(DeviceCodeResult deviceCodeResult, Callback callback) {
        MicrosoftAuthService.DeviceCodeResult svcResult = new MicrosoftAuthService.DeviceCodeResult(
            deviceCodeResult.userCode, deviceCodeResult.verificationUri,
            deviceCodeResult.deviceCode, deviceCodeResult.expiresIn, deviceCodeResult.interval);
        return CompletableFuture.supplyAsync(() -> executeWithCode(svcResult, callback),
                ShutdownManager.getInstance().getExecutorService());
    }

    private static AuthResult executeWithCode(MicrosoftAuthService.DeviceCodeResult svcResult, Callback callback) {
        MicrosoftAuthService.AuthResult result = authService.executeDeviceCodeFlow(svcResult, new MicrosoftAuthService.Callback() {
            @Override public void onStatus(String status) { callback.onStatus(status); }
            @Override public void onDeviceCode(MicrosoftAuthService.DeviceCodeResult dcr) {
                callback.onDeviceCode(DeviceCodeResult.from(dcr));
            }
        });
        return AuthResult.from(result);
    }

    public static CompletableFuture<AuthResult> refreshSession() {
        return CompletableFuture.supplyAsync(() -> AuthResult.from(authService.refreshSession()),
                ShutdownManager.getInstance().getExecutorService());
    }

    public interface Callback {
        void onStatus(String status);
        default void onDeviceCode(DeviceCodeResult deviceCode) {}
    }
}
