package de.neokit.launcher.service;

import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.ui.auth.AuthManager;
import de.neokit.launcher.ui.auth.MicrosoftAuthProvider.AuthResult;
import de.neokit.launcher.ui.auth.MicrosoftAuthProvider.Callback;
import java.util.concurrent.CompletableFuture;

public class AuthServiceImpl implements AuthService {

    public AuthServiceImpl() {
        ServiceRegistry.getInstance().register(AuthService.class, this);
    }

    @Override public boolean isAuthenticated() { return AuthManager.isAuthenticated(); }
    @Override public String getAuthMode() { return AuthManager.getAuthMode(); }
    @Override public void setAuthMode(String mode) { AuthManager.setAuthMode(mode); }
    @Override public String getUsername() { return AuthManager.getUsername(); }
    @Override public void setUsername(String username) { AuthManager.setUsername(username); }
    @Override public String getUUID() { return AuthManager.getUUID(); }
    @Override public void setUUID(String uuid) { AuthManager.setUUID(uuid); }
    @Override public String getAccessToken() { return AuthManager.getAccessToken(); }
    @Override public void setAccessToken(String token) { AuthManager.setAccessToken(token); }
    @Override public String getRefreshToken() { return AuthManager.getRefreshToken(); }
    @Override public void setRefreshToken(String token) { AuthManager.setRefreshToken(token); }
    @Override public void init() { AuthManager.init(); }
    @Override public void loginOffline(String username) { AuthManager.loginOffline(username); }
    @Override public void loginDemo() { AuthManager.loginDemo(); }
    @Override public CompletableFuture<AuthResult> loginMicrosoft(Callback callback) { return AuthManager.loginMicrosoft(callback); }
    @Override public CompletableFuture<AuthResult> refreshMicrosoftSession() { return AuthManager.refreshMicrosoftSession(); }
    @Override public void logout() { AuthManager.logout(); }
    @Override public String[] getLaunchArguments() { return AuthManager.getLaunchArguments(); }
    @Override public void clearCredentials() { AuthManager.clearCredentials(); }
    @Override public String getSessionInfo() { return AuthManager.getSessionInfo(); }
}
