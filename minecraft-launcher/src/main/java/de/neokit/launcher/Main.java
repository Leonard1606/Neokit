package de.neokit.launcher;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.launcher_core.GpuDetector;
import de.neokit.launcher.service.*;
import de.neokit.launcher.ui.MainWindow;
import de.neokit.launcher.ui.auth.AuthManager;
import de.neokit.launcher.ui.auth.MicrosoftAuthProvider;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;

import javax.swing.*;
public class Main {
    public static void main(String[] args) {
        try {
            if (PlatformPaths.isLinux()) {
                System.setProperty("neokit.log.dir", PlatformPaths.getLogDirectory().toString());
            }
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            
            NeoKitLogger.init();
            initServices();
            ConfigManager.loadConfig();
            AuthManager.init();
            GpuDetector.detectSystemInfoAsync();

            boolean hasRefreshToken = ConfigManager.isAuthenticated()
                    && ConfigManager.getRefreshToken() != null
                    && !ConfigManager.getRefreshToken().isEmpty();

            if (hasRefreshToken) {
                NeoKitLogger.info("Refreshing Microsoft session on startup...");
                MicrosoftAuthProvider.refreshSession().thenAccept(result -> {
                    if (result.success) {
                        NeoKitLogger.info("Startup session refresh successful for: " + result.username);
                    } else {
                        NeoKitLogger.warning("Startup session refresh failed: " + result.error);
                    }
                });
            } else {
                String authMode = ConfigManager.getAuthMode();
                NeoKitLogger.info("No refresh token available (authMode=" + authMode + ")");
            }

            SwingUtilities.invokeLater(() -> {
                new MainWindow().setVisible(true);
            });

        } catch (Exception e) {
            NeoKitLogger.error("Failed to start launcher: " + e.getMessage(), e);
            JOptionPane.showMessageDialog(null,
                    "Failed to start: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private static void initServices() {
        new ConfigServiceImpl();
        new AuthServiceImpl();
        new VersionServiceImpl();
        new GameLaunchServiceImpl();
        new ModrinthServiceImpl();
        new EncryptionServiceImpl();
        new MicrosoftAuthService();
        new VersionFileService();
        new LibraryResolver();
        new AssetDownloader();
        new NativeExtractor();
        new GameProcessBuilder();
    }
}
