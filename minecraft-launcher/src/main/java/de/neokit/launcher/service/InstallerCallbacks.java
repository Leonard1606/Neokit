package de.neokit.launcher.service;

import java.util.concurrent.CancellationException;

public interface InstallerCallbacks {
    InstallerCallbacks NONE = new InstallerCallbacks() {
        @Override public boolean isCancelled() { return false; }
        @Override public void onStart(String status) {}
        @Override public boolean onProgress(long completed, long total, String status) { return true; }
    };

    boolean isCancelled();

    void onStart(String status);

    boolean onProgress(long completed, long total, String status);

    default void checkCancelled() {
        if (isCancelled()) {
            throw new CancellationException("Installation cancelled.");
        }
    }
}
