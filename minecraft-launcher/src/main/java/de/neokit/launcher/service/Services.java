package de.neokit.launcher.service;

import de.neokit.launcher.framework.ServiceRegistry;

public class Services {

    private Services() {}

    public static ConfigService config() {
        return ServiceRegistry.getInstance().get(ConfigService.class);
    }

    public static AuthService auth() {
        return ServiceRegistry.getInstance().get(AuthService.class);
    }

    public static VersionService versions() {
        return ServiceRegistry.getInstance().get(VersionService.class);
    }

    public static GameLaunchService launcher() {
        return ServiceRegistry.getInstance().get(GameLaunchService.class);
    }

    public static ModrinthService modrinth() {
        return ServiceRegistry.getInstance().get(ModrinthService.class);
    }

    public static EncryptionService encryption() {
        return ServiceRegistry.getInstance().get(EncryptionService.class);
    }

    public static MicrosoftAuthService microsoftAuth() {
        return ServiceRegistry.getInstance().get(MicrosoftAuthService.class);
    }

    public static VersionFileService versionFiles() {
        return ServiceRegistry.getInstance().get(VersionFileService.class);
    }

    public static LibraryResolver libraryResolver() {
        return ServiceRegistry.getInstance().get(LibraryResolver.class);
    }

    public static AssetDownloader assetDownloader() {
        return ServiceRegistry.getInstance().get(AssetDownloader.class);
    }

    public static NativeExtractor nativeExtractor() {
        return ServiceRegistry.getInstance().get(NativeExtractor.class);
    }

    public static GameProcessBuilder processBuilder() {
        return ServiceRegistry.getInstance().get(GameProcessBuilder.class);
    }
}
