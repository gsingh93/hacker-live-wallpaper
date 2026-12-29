// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper.settings;

import androidx.annotation.MainThread;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

/** Publish immutable settings to all active engines when a settings window applies changes. */
@MainThread
public final class SettingsCoordinator {
    private final Set<Consumer<WallpaperSettings>> listeners = new LinkedHashSet<>();
    private WallpaperSettings applied;

    public SettingsCoordinator(WallpaperSettings initial) {
        applied = initial;
    }

    public void subscribe(Consumer<WallpaperSettings> listener) {
        listeners.add(listener);
        listener.accept(applied);
    }

    public void unsubscribe(Consumer<WallpaperSettings> listener) {
        listeners.remove(listener);
    }

    public void applyIfChanged(WallpaperSettings current) {
        if (current.equals(applied)) return;
        applied = current;
        for (Consumer<WallpaperSettings> listener : listeners) listener.accept(current);
    }
}
