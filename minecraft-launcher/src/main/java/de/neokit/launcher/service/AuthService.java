package de.neokit.launcher.service;

import de.neokit.launcher.ui.auth.MicrosoftAuthProvider.AuthResult;
import de.neokit.launcher.ui.auth.MicrosoftAuthProvider.Callback;
import java.util.concurrent.CompletableFuture;

public interface AuthService {
    boolean isAuthenticated();
    String getAuthMode();
    void setAuthMode(String mode);
    String getUsername();
    void setUsername(String username);
    String getUUID();
    void setUUID(String uuid);
    String getAccessToken();
    void setAccessToken(String token);
    String getRefreshToken();
    void setRefreshToken(String token);
    void init();
    void loginOffline(String username);
    void loginDemo();
    CompletableFuture<AuthResult> loginMicrosoft(Callback callback);
    CompletableFuture<AuthResult> refreshMicrosoftSession();
    void logout();
    String[] getLaunchArguments();
    void clearCredentials();
    String getSessionInfo();
}
