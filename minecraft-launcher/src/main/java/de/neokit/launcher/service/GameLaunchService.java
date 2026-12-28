package de.neokit.launcher.service;

import java.util.concurrent.CompletableFuture;

public interface GameLaunchService {
    CompletableFuture<Void> launchMinecraft(String versionId, String javaPath, Object parent, String authMode);
}
