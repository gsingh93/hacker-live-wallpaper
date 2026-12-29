// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper;

import android.app.WallpaperColors;
import android.graphics.Color;
import android.os.Build;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

import androidx.annotation.RequiresApi;
import androidx.core.graphics.ColorUtils;

import com.gulshansingh.hackerlivewallpaper.settings.SettingsCoordinator;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings;

import java.util.Random;
import java.util.function.Consumer;

/** The preview and each live surface own independent clocks, columns and drawing state. */
public class HackerWallpaperService extends WallpaperService {
    @Override
    public Engine onCreateEngine() {
        return new HackerWallpaperEngine();
    }

    private final class HackerWallpaperEngine extends Engine {
        private final WallpaperAnimation animation = new WallpaperAnimation(new Random());
        private final Consumer<WallpaperSettings> listener = this::configure;
        private WallpaperSettings.Colors colors;
        private final SettingsCoordinator coordinator =
                ((WallpaperApplication) getApplication()).settingsCoordinator();

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            coordinator.subscribe(listener);
        }

        private void configure(WallpaperSettings settings) {
            WallpaperSettings.Colors previous = colors;
            colors = settings.colors();
            animation.configure(settings);
            if (Build.VERSION.SDK_INT >= 27 && previous != null && !colors.equals(previous))
                notifyColorsChanged();
        }

        // Report the stable palette, independent of the positions of the falling columns.
        @Override
        @RequiresApi(27)
        public WallpaperColors onComputeColors() {
            if (colors == null) return null;
            int background = colors.background();
            Color primary = Color.valueOf(background);
            Color secondary =
                    colors.foreground() == background ? null : Color.valueOf(colors.foreground());
            if (Build.VERSION.SDK_INT < 31) return new WallpaperColors(primary, secondary, null);

            // Request a contrast adjustment only where the opposite color would be hard to see.
            int hints = 0;
            if (ColorUtils.calculateContrast(Color.WHITE, background) < 3.0)
                hints = WallpaperColors.HINT_SUPPORTS_DARK_TEXT;
            else if (ColorUtils.calculateContrast(Color.BLACK, background) < 3.0)
                hints = WallpaperColors.HINT_SUPPORTS_DARK_THEME;
            return new WallpaperColors(primary, secondary, null, hints);
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            animation.resize(holder, width, height);
        }

        @Override
        public void onSurfaceRedrawNeeded(SurfaceHolder holder) {
            super.onSurfaceRedrawNeeded(holder);
            animation.redraw();
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            super.onVisibilityChanged(visible);
            animation.setVisible(visible);
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            animation.releaseSurface();
            super.onSurfaceDestroyed(holder);
        }

        @Override
        public void onDestroy() {
            coordinator.unsubscribe(listener);
            animation.setVisible(false);
            animation.releaseSurface();
            super.onDestroy();
        }
    }
}
