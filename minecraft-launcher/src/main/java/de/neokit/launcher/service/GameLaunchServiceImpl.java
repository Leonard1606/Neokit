package de.neokit.launcher.service;

import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.launcher_core.GameLauncher;
import java.util.concurrent.CompletableFuture;

public class GameLaunchServiceImpl implements GameLaunchService {

    public GameLaunchServiceImpl() {
        ServiceRegistry.getInstance().register(GameLaunchService.class, this);
    }

    @Override
    public CompletableFuture<Void> launchMinecraft(String versionId, String javaPath, Object parent, String authMode) {
        return GameLauncher.launchMinecraft(versionId, javaPath, parent, authMode);
    }
}
