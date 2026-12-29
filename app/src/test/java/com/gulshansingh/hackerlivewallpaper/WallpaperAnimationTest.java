// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper;

import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.BACKGROUND;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.BITS;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.DEPTH;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.FALL;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.FOREGROUND;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.HIGHLIGHT;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.HIGHLIGHT_COUNT;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.SIZE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.STEPPED;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.read;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.Choreographer;
import android.view.SurfaceHolder;

import androidx.preference.PreferenceManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowChoreographer;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.Random;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {24, 33, 35, 36, 37})
public class WallpaperAnimationTest {
    private final Context context = RuntimeEnvironment.getApplication();
    private final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    private int delay;
    private final WallpaperAnimation animation =
            new WallpaperAnimation(
                    new Random() {
                        @Override
                        public int nextInt(int bound) {
                            return bound == 6000 ? delay : 0;
                        }

                        @Override
                        public double nextDouble() {
                            return 0;
                        }
                    });

    private static class Surface extends Canvas {
        int locks;
        int posts;
        int background;
        int glyphColor;
        float lastY;
        boolean available = true;
        final SurfaceHolder holder =
                (SurfaceHolder)
                        Proxy.newProxyInstance(
                                SurfaceHolder.class.getClassLoader(),
                                new Class<?>[] {SurfaceHolder.class},
                                (proxy, method, args) -> {
                                    switch (method.getName()) {
                                        case "lockCanvas":
                                            locks++;
                                            return available ? this : null;
                                        case "unlockCanvasAndPost":
                                            assertEquals(this, args[0]);
                                            posts++;
                                            return null;
                                        default:
                                            throw new AssertionError(method.getName());
                                    }
                                });

        @Override
        public void drawColor(int color) {
            background = color;
        }

        @Override
        public void drawText(String text, float x, float y, Paint paint) {
            glyphColor = paint.getColor() & 0xffffff;
            lastY = y;
        }
    }

    private final Surface surface = new Surface();

    @Before
    public void setUp() {
        // Advance vsync with the test looper, never recursively while idling it.
        ShadowChoreographer.setPaused(true);
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
        prefs.edit().clear().putBoolean(DEPTH, false).putInt(BITS, 1).apply();
        animation.configure(read(context));
    }

    @After
    public void release() {
        animation.releaseSurface();
    }

    private void frame(long millis) {
        // Deliver the posted callback at a deterministic display timestamp.
        Choreographer.getInstance().removeFrameCallback(animation);
        animation.doFrame(millis * 1_000_000L);
    }

    private void start() {
        animation.resize(surface.holder, 1, 1000);
        animation.setVisible(true);
        frame(0);
    }

    @Test
    public void steppedColumnsOnlyPostOnStepsAndResumeWithoutReplayingStalls() {
        prefs.edit().putBoolean(STEPPED, true).apply();
        animation.configure(read(context));
        delay = 500;
        start();
        frame(550);
        assertEquals(1, surface.posts);
        frame(600);
        assertEquals(2, surface.posts);
        assertEquals(0, surface.lastY, 0);
        frame(650);
        assertEquals(2, surface.posts);
        frame(600650);
        assertEquals(3, surface.posts);
        assertEquals(36, surface.lastY, 0);
    }

    @Test
    public void changingHighlightsDoesNotRestartFallingColumns() {
        start();
        frame(200);
        assertEquals(36, surface.lastY, .001);
        prefs.edit().putInt(HIGHLIGHT_COUNT, 2).apply();
        animation.configure(read(context));
        frame(300);
        assertEquals(72, surface.lastY, .001);
        assertEquals(2, read(context).highlight().count());
        prefs.edit().putBoolean(HIGHLIGHT, true).apply();
        animation.configure(read(context));
        frame(400);
        assertEquals(108, surface.lastY, .001);
        assertEquals(0xffffff, surface.glyphColor);
        assertEquals(2, read(context).forRendering().highlight().count());
        prefs.edit().putInt(HIGHLIGHT_COUNT, 3).apply();
        animation.configure(read(context));
        frame(500);
        assertEquals(144, surface.lastY, .001);
    }

    @Test
    public void colorChangesWhileHiddenKeepThePositionAndPartialStep() {
        prefs.edit().putBoolean(STEPPED, true).apply();
        animation.configure(read(context));
        start();
        frame(200);
        frame(250);
        assertEquals(36, surface.lastY, .001);
        animation.setVisible(false);
        int posts = surface.posts;
        prefs.edit().putInt(BACKGROUND, 0xffffffff).putInt(FOREGROUND, 0xff123456).apply();
        animation.configure(read(context));
        assertEquals(posts, surface.posts);
        animation.setVisible(true);
        frame(1000);
        assertEquals(36, surface.lastY, .001);
        assertEquals(0xffffffff, surface.background);
        assertEquals(0x123456, surface.glyphColor);
        frame(1050);
        assertEquals(72, surface.lastY, .001);
    }

    @Test
    public void highRefreshPacesDrawsWithoutLosingTravel() {
        start();
        for (int ms = 1; ms <= 1000; ms++) frame(ms);
        assertEquals(61, surface.posts);
        assertEquals(324f, surface.lastY, .001f);
    }

    @Test
    public void alternatingEarlyVsyncsPreserveFrameRateAndTravel() {
        for (int hz : new int[] {60, 90, 120}) {
            for (long early : new long[] {1_000, 100_000}) {
                int before = surface.posts;
                start();
                for (int i = 1; i <= 2 * hz; i++) {
                    Choreographer.getInstance().removeFrameCallback(animation);
                    animation.doFrame(Math.round(1e9 * i / hz) - (i % 2) * early);
                }
                assertEquals(before + 121, surface.posts);
                assertEquals(684f, surface.lastY, .001f);
                animation.releaseSurface();
            }
        }
    }

    @Test
    public void fractionalMovementAccumulatesWithoutRepostingTheSamePixel() {
        prefs.edit().putInt(SIZE, 10).putInt(FALL, 50).putBoolean(DEPTH, true).apply();
        animation.configure(read(context));
        start();
        frame(17);
        assertEquals(1, surface.posts);
        frame(34);
        assertEquals(2, surface.posts);
        assertEquals(-8f + 20.48f * .034f, surface.lastY, .001f);
    }

    @Test
    public void noRedrawWhileAllColumnsWaitAndNoCatchUpAfterStall() {
        delay = 3000;
        start();
        frame(1000);
        frame(2000);
        frame(3000);
        assertEquals(1, surface.posts);
        frame(3100);
        assertEquals(0, surface.lastY, .001f);
        frame(603100);
        assertEquals(3, surface.posts);
        assertEquals(6, surface.lastY, .001f);
    }

    @Test
    public void hideAndResumeDoNotAdvanceTheClockOrRebuildColumns() {
        animation.setVisible(true);
        frame(10);
        assertEquals(0, surface.locks);
        start();
        frame(200);
        assertEquals(36, surface.lastY, .001f);
        animation.setVisible(false);
        frame(50000);
        assertEquals(2, surface.posts);
        animation.setVisible(true);
        frame(60000);
        assertEquals(36, surface.lastY, .001f);
        animation.configure(read(context));
        animation.setVisible(true);
        animation.resize(surface.holder, 1, 1000);
        frame(60100);
        assertEquals(72, surface.lastY, .001f);
    }

    @Test
    public void explicitRedrawBeforeVisibilityPostsOnceWithoutStartingTheClock() {
        var controller = Robolectric.buildService(HackerWallpaperService.class).create();
        var engine = controller.get().onCreateEngine();
        try {
            engine.onCreate(surface.holder);
            engine.onSurfaceCreated(surface.holder);
            engine.onSurfaceChanged(surface.holder, 0, 50, 500);
            assertEquals(0, surface.locks);
            engine.onSurfaceRedrawNeeded(surface.holder);
            assertEquals(1, surface.posts);
            assertEquals(0xff000000, surface.background);
            engine.onVisibilityChanged(true);
            engine.onVisibilityChanged(false);
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(7));
            assertEquals(1, surface.locks);
            engine.onSurfaceDestroyed(surface.holder);
            engine.onSurfaceRedrawNeeded(surface.holder);
            assertEquals(1, surface.locks);
        } finally {
            engine.onDestroy();
            controller.destroy();
        }
    }

    @Test
    public void missingCanvasRetriesAndSurfaceReplacementDropsOldFrames() {
        surface.available = false;
        start();
        assertEquals(1, surface.locks);
        assertEquals(0, surface.posts);
        surface.available = true;
        frame(100);
        assertEquals(1, surface.posts);
        animation.releaseSurface();
        frame(500);
        animation.redraw();
        assertEquals(2, surface.locks);
        Surface replacement = new Surface();
        animation.resize(replacement.holder, 0, 0);
        frame(1000);
        assertEquals(0, replacement.locks);
        animation.resize(replacement.holder, 1, 100);
        frame(1100);
        assertEquals(1, replacement.posts);
        assertEquals(2, surface.locks);
    }

    @Test
    public void liveAndPreviewReceiveChangesAndStopIndependently() {
        var controller = Robolectric.buildService(HackerWallpaperService.class).create();
        var coordinator = ((WallpaperApplication) context).settingsCoordinator();
        var main = shadowOf(Looper.getMainLooper());
        Surface other = new Surface();
        try {
            WallpaperService.Engine live = controller.get().onCreateEngine();
            WallpaperService.Engine preview = controller.get().onCreateEngine();
            live.onCreate(surface.holder);
            preview.onCreate(other.holder);
            live.onVisibilityChanged(true);
            live.onSurfaceChanged(surface.holder, 0, 50, 500);
            preview.onSurfaceChanged(other.holder, 0, 20, 100);
            main.idleFor(Duration.ofMillis(50));
            assertTrue(surface.posts > 0);
            assertEquals(0, other.posts);
            preview.onVisibilityChanged(true);
            prefs.edit().putInt(BACKGROUND, 0xff123456).apply();
            coordinator.applyIfChanged(read(context));
            main.idleFor(Duration.ofMillis(50));
            assertEquals(0xff123456, surface.background);
            assertEquals(0xff123456, other.background);
            preview.onSurfaceDestroyed(other.holder);
            int lastPreview = other.locks;
            live.onSurfaceRedrawNeeded(surface.holder);
            live.onDestroy();
            int lastLive = surface.locks;
            prefs.edit().putInt(BACKGROUND, 0xff987654).apply();
            coordinator.applyIfChanged(read(context));
            main.idleFor(Duration.ofSeconds(7));
            assertEquals(lastPreview, other.locks);
            assertEquals(lastLive, surface.locks);
            preview.onSurfaceChanged(other.holder, 0, 20, 100);
            main.idleFor(Duration.ofMillis(50));
            assertEquals(0xff987654, other.background);
            preview.onDestroy();
        } finally {
            controller.destroy();
        }
    }
}
