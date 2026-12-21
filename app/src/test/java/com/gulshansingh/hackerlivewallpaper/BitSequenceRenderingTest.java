package com.gulshansingh.hackerlivewallpaper;

import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.BITS;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.CHANGE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.DEPTH;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.FALL;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.FOREGROUND;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.MODE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.SIZE;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.robolectric.util.ReflectionHelpers.callInstanceMethod;
import static org.robolectric.util.ReflectionHelpers.getField;
import static org.robolectric.util.ReflectionHelpers.getStaticField;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;

import androidx.preference.PreferenceManager;

import com.gulshansingh.hackerlivewallpaper.settings.CharacterMode;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {24, 33, 35, 36, 37})
public class BitSequenceRenderingTest {

    private Context context;
    private SharedPreferences prefs;

    @Before
    public void setup() {
        context = RuntimeEnvironment.getApplication();
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit().clear().apply();
    }

    private static class Capture extends Canvas {
        final List<String> symbols = new ArrayList<>();
        final List<Integer> alpha = new ArrayList<>();

        final List<Float> baselines = new ArrayList<>();
        final List<Integer> colors = new ArrayList<>();

        @Override
        public void drawText(String text, float x, float y, Paint paint) {
            baselines.add(y);
            colors.add(paint.getColor() & 0xffffff);
            symbols.add(text);
            alpha.add(paint.getAlpha());
        }
    }

    private Capture render(CharacterMode mode, String text) {
        prefs.edit().putString(MODE, mode.id).putString(mode.key, text).apply();
        BitSequence.configure(context);
        BitSequence seq = new BitSequence(0, 1000);
        seq.pause();
        seq.y = 36;
        Capture capture = new Capture();
        seq.draw(capture);
        return capture;
    }

    @Test
    public void exactTextKeepsSpacingColorAndDirectionRegardlessOfBitCount() {
        prefs.edit().putBoolean(DEPTH, false).putInt(SIZE, 27).putInt(BITS, 1)
                .putInt(FOREGROUND, 0xff1278ab).apply();
        Capture c = render(CharacterMode.EXACT, "abc");
        assertEquals(Arrays.asList("c", "b", "a"), c.symbols);
        assertEquals(Arrays.asList(36f, 63f, 90f), c.baselines);
        assertEquals(Arrays.asList(0x1278ab, 0x1278ab, 0x1278ab), c.colors);
    }

    @Test
    public void singleSymbolIsAlwaysTheBrightTip() {
        prefs.edit().putInt(BITS, 1).apply();
        Capture c = render(CharacterMode.RANDOM, "X");
        assertEquals(Arrays.asList("X"), c.symbols);
        assertEquals(Arrays.asList(240), c.alpha);
    }

    @Test
    public void firstGraphemeLeads() {
        Capture c = render(CharacterMode.EXACT, "👩‍👩‍👧‍👧éZ");
        assertEquals(Arrays.asList("Z", "é", "👩‍👩‍👧‍👧"), c.symbols);
        assertEquals(Arrays.asList(80, 160, 240), c.alpha);
    }

    @Test
    public void longAlpha() {
        Capture c = render(CharacterMode.EXACT, "x".repeat(1000));
        assertEquals(1000, c.alpha.size());
        for (int i = 0; i < 1000; i++)
            assertEquals(Math.round((i + 1) * 240f / 1000), c.alpha.get(i).intValue());
    }

    @Test
    public void randomColumnsClampAt32WithFullBrightnessAtTheTip() {
        prefs.edit().putInt(BITS, 33).apply();
        Capture c = render(CharacterMode.RANDOM, "AB");
        assertEquals(32, c.symbols.size());
        assertEquals(240, c.alpha.get(31).intValue());
    }

    @Test
    public void randomWholeGraphemes() {
        Capture c = render(CharacterMode.RANDOM, "👩‍👩‍👧‍👧é");
        assertEquals(10, c.symbols.size());
        for (String symbol : c.symbols)
            assertTrue(symbol.equals("👩‍👩‍👧‍👧") || symbol.equals("é"));
    }

    private float advance(BitSequence sequence, float start) {
        synchronized (sequence) {
            sequence.y = start;
            callInstanceMethod(sequence, "tick");
            sequence.pause();
            return sequence.y;
        }
    }

    @Test
    public void independentSpeed() {
        for (int percent : new int[] {50, 100, 137, 200}) {
            prefs.edit().putBoolean(DEPTH, false).putInt(CHANGE, percent).apply();
            BitSequence.configure(context);
            int period = getStaticField(BitSequence.Style.class, "changeBitSpeed");
            assertEquals(10000 / percent, period);
            assertEquals(360f, advance(new BitSequence(0, 1000), 0) * 1000 / period, 0.001f);
        }
    }

    @Test
    public void fractionalSpeed() {
        prefs.edit().putBoolean(DEPTH, false).putInt(SIZE, 11).putInt(FALL, 55).apply();
        BitSequence.configure(context);
        assertEquals(6.05f, advance(new BitSequence(0, 1000), 0), 0.001f);
    }

    @Test
    public void previewHeightIsLocal() {
        prefs.edit().putBoolean(DEPTH, false).apply();
        BitSequence.configure(context);
        BitSequence live = new BitSequence(0, 1000);
        BitSequence preview = new BitSequence(0, 100);
        assertEquals(126f, advance(live, 90), 0f);
        assertTrue(advance(preview, 90) < 0);
    }

    @Test
    public void pausedResetStaysPaused() {
        BitSequence.configure(context);
        BitSequence seq = new BitSequence(0, 100);
        seq.pause();
        Object task = getField(seq, "future");
        callInstanceMethod(seq, "reset");
        assertSame(task, getField(seq, "future"));
        float start = seq.y;
        callInstanceMethod(seq, "tick");
        assertEquals(start, seq.y, 0);
    }
}
