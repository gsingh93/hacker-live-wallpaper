package com.gulshansingh.hackerlivewallpaper;

import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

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
        private final Consumer<WallpaperSettings> listener = animation::configure;
        private final SettingsCoordinator coordinator =
                ((WallpaperApplication) getApplication()).settingsCoordinator();

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            coordinator.subscribe(listener);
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
