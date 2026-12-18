package com.gulshansingh.hackerlivewallpaper.settings;

import androidx.annotation.MainThread;

/** Tracks the last successful settings application across activity instances. */
public final class SettingsCoordinator {
    private WallpaperSettings applied;

    public SettingsCoordinator(WallpaperSettings initial) {
        applied = initial;
    }

    @MainThread
    public void applyIfChanged(WallpaperSettings current, Runnable apply) {
        if (current.equals(applied)) return;
        apply.run();
        applied = current;
    }
}
