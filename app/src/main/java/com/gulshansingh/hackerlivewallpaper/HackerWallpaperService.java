package com.gulshansingh.hackerlivewallpaper;


import android.graphics.Canvas;
import android.os.Handler;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

import java.util.ArrayList;
import java.util.List;

/** Each wallpaper engine draws its own columns on the surface provided by Android. */
public class HackerWallpaperService extends WallpaperService {

    private static boolean reset = false;
    private static boolean previewReset = false;

    private int r, g, b;

    /** Request a rebuild on the next visible draw of the preview and the live wallpaper. */
    public static void reset() {
        previewReset = true;
        reset = true;
    }

    @Override
    public Engine onCreateEngine() {
        return new HackerWallpaperEngine();
    }

    public class HackerWallpaperEngine extends Engine {

        private final Handler handler = new Handler();
        private boolean visible = true;

        /** Columns for this engine’s current surface. */
        private final List<BitSequence> sequences = new ArrayList<>();

        private int width, height;

        /** Callback posted to the engine thread while the wallpaper is visible. */
        private final Runnable drawRunnable = this::draw;

        /** Apply pending settings, paint the background and draw the columns. */
        private void draw() {
            if (visible) {
                // We can't have just one reset flag, because then the preview
                // would consume that flag and the actual wallpaper wouldn't be
                // reset
                if (previewReset && isPreview()) {
                    previewReset = false;
                    resetSequences();
                } else if (reset && !isPreview()) {
                    reset = false;
                    resetSequences();
                }
                SurfaceHolder holder = getSurfaceHolder();
                Canvas c = holder.lockCanvas();
                try {
                    if (c != null) {
                        c.drawARGB(255, r, g, b);

                        for (int i = 0; i < sequences.size(); i++) {
                            sequences.get(i).draw(c);
                        }
                    }
                } finally {
                    if (c != null) {
                        holder.unlockCanvasAndPost(c);
                    }
                }

                // Remove the runnable, and only schedule the next run if
                // visible
                handler.removeCallbacks(drawRunnable);

                handler.post(drawRunnable);
            } else {
                pause();
            }
        }

        private void resetSequences() {
            int color =
                    com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.read(
                                    getApplicationContext())
                            .background();
            r = (color >> 16) & 0xFF;
            g = (color >> 8) & 0xFF;
            b = (color >> 0) & 0xFF;
            stop();
            sequences.clear();
            float columnWidth = BitSequence.getWidth();
            int numSequences = (int) (1.5 * width / columnWidth);
            for (int i = 0; i < numSequences; i++) {
                sequences.add(new BitSequence((int) (i * columnWidth / 1.5), height));
            }
            start();
        }

        private void pause() {
            handler.removeCallbacks(drawRunnable);
            for (int i = 0; i < sequences.size(); i++) {
                sequences.get(i).pause();
            }
        }

        private void start() {
            handler.post(drawRunnable);
            for (int i = 0; i < sequences.size(); i++) {
                sequences.get(i).unpause();
            }
        }

        private void stop() {
            handler.removeCallbacks(drawRunnable);
            for (int i = 0; i < sequences.size(); i++) {
                sequences.get(i).stop();
            }
        }

        @Override
        public void onSurfaceCreated(SurfaceHolder holder) {
            super.onSurfaceCreated(holder);
            BitSequence.configure(getApplicationContext());
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            super.onSurfaceDestroyed(holder);
            pause();
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            this.width = width;

            this.height = height;

            // Initialize BitSequences
            resetSequences();
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            super.onVisibilityChanged(visible);
            if (visible) {
                start();
            } else {
                pause();
            }
            this.visible = visible;
        }
    }
}
