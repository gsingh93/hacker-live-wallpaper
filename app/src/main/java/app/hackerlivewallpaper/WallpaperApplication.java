// SPDX-License-Identifier: GPL-3.0-only

package app.hackerlivewallpaper;

import android.app.Application;

import app.hackerlivewallpaper.settings.SettingsCoordinator;
import app.hackerlivewallpaper.settings.WallpaperSettings;

public class WallpaperApplication extends Application {
    private SettingsCoordinator coordinator;

    // The launcher and wallpaper picker can open independent settings windows.
    SettingsCoordinator settingsCoordinator() {
        if (coordinator == null)
            coordinator = new SettingsCoordinator(WallpaperSettings.read(this));
        return coordinator;
    }
}
