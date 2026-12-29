// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper;

import android.graphics.Canvas;
import android.view.Choreographer;
import android.view.SurfaceHolder;

import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings;

import java.util.Random;

/** One display-synchronized clock per surface. All entry points run on the main thread. */
final class WallpaperAnimation implements Choreographer.FrameCallback {
    private static final long FRAME_NANOS = 1_000_000_000L / 60;
    // Accept slightly early vsyncs without moving the nominal 60 Hz deadline.
    private static final long VSYNC_TOLERANCE_NANOS = 500_000L;
    private static final long STALL_NANOS = 250_000_000L;

    private final Choreographer choreographer = Choreographer.getInstance();
    private final Random random;
    private WallpaperSettings settings;
    private SurfaceHolder holder;
    private int width;
    private int height;
    private BitSequence.TextLayout layout;
    private BitSequence[] columns;
    private boolean visible;
    private boolean pending;
    private boolean dirty;
    private long lastFrame = -1;
    private long nextFrame;
    private long idleNanos;

    WallpaperAnimation(Random random) {
        this.random = random;
    }

    void configure(WallpaperSettings preferences) {
        WallpaperSettings next = preferences.forRendering();
        if (next.equals(settings)) return;
        WallpaperSettings previous = settings;
        settings = next;
        if (columns == null || !canRestyle(previous, next)) {
            rebuild();
            return;
        }
        BitSequence.Style style = new BitSequence.Style(next, layout);
        for (BitSequence column : columns) column.restyle(style);
        dirty = true;
        if (visible) {
            // Wake a sleeping stepped animation without losing elapsed time or its partial step.
            cancelFrame();
            postFrame(0);
        }
    }

    private static boolean canRestyle(WallpaperSettings before, WallpaperSettings after) {
        return before.mode() == after.mode()
                && before.text().equals(after.text())
                && before.motion().equals(after.motion())
                && before.trail().textSize() == after.trail().textSize()
                && before.trail().numBits() == after.trail().numBits()
                && before.trail().depth() == after.trail().depth();
    }

    void resize(SurfaceHolder holder, int width, int height) {
        if (this.holder == holder && this.width == width && this.height == height) return;
        this.holder = holder;
        this.width = width;
        this.height = height;
        rebuild();
    }

    private void rebuild() {
        stopClock();
        columns = null;
        layout = null;
        dirty = true;
        if (visible) startClock();
    }

    void setVisible(boolean visible) {
        if (this.visible == visible) return;
        this.visible = visible;
        if (visible) {
            dirty = true;
            startClock();
        } else {
            stopClock();
        }
    }

    void releaseSurface() {
        stopClock();
        holder = null;
        columns = null;
        layout = null;
    }

    private void startClock() {
        if (ensureColumns()) postFrame(0);
    }

    private boolean ensureColumns() {
        if (holder == null || width <= 0 || height <= 0 || settings == null) return false;
        if (columns == null) {
            layout = new BitSequence.TextLayout(settings);
            BitSequence.Style style = new BitSequence.Style(settings, layout);
            int count = Math.max(1, (int) (width / layout.columnSpacing));
            columns = new BitSequence[count];
            for (int i = 0; i < count; i++) {
                int x = (int) (i * layout.columnSpacing);
                columns[i] = new BitSequence(style, x, height, random);
            }
        }
        return true;
    }

    private void postFrame(long delayMillis) {
        if (pending) return;
        pending = true;
        choreographer.postFrameCallbackDelayed(this, delayMillis);
    }

    private void cancelFrame() {
        if (pending) choreographer.removeFrameCallback(this);
        pending = false;
    }

    private void stopClock() {
        cancelFrame();
        lastFrame = -1;
        idleNanos = 0;
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!pending) return;
        pending = false;
        if (!visible || columns == null) return;
        // Keep a stable phase on high-refresh displays. A late frame never queues extra frames.
        if (lastFrame >= 0 && frameTimeNanos < nextFrame - VSYNC_TOLERANCE_NANOS) {
            postFrame(0);
            return;
        }
        long elapsed = lastFrame < 0 ? 0 : frameTimeNanos - lastFrame;
        // Honor scheduled sleeps, but resume with just one frame after process suspension.
        long step = elapsed > idleNanos + STALL_NANOS ? idleNanos + FRAME_NANOS : elapsed;
        nextFrame =
                lastFrame < 0 || frameTimeNanos - nextFrame >= FRAME_NANOS
                        ? frameTimeNanos + FRAME_NANOS
                        : nextFrame + FRAME_NANOS;
        lastFrame = frameTimeNanos;
        idleNanos = Long.MAX_VALUE;
        for (BitSequence column : columns) {
            dirty |= column.advance(step);
            idleNanos = Math.min(idleNanos, column.nanosUntilUpdate());
        }
        if (dirty) redraw();
        // Sleep until the next entrance or step when no column is moving smoothly.
        postFrame(dirty ? 0 : idleNanos / 1_000_000L);
    }

    // Android can request a synchronous first buffer before announcing visibility.
    // A single redraw neither advances the columns nor starts the frame clock.
    void redraw() {
        if (!ensureColumns()) return;
        dirty = true;
        Canvas canvas = holder.lockCanvas();
        if (canvas == null) return;
        try {
            canvas.drawColor(settings.colors().background());
            for (BitSequence column : columns) column.draw(canvas);
            dirty = false;
        } finally {
            holder.unlockCanvasAndPost(canvas);
        }
    }
}
