// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper;

import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.BITS;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.CHANGE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.DEPTH;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.FADE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.FALL;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.FOREGROUND;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.HIGHLIGHT;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.HIGHLIGHT_COUNT;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.MODE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.SIZE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.STEPPED;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Picture;

import androidx.preference.PreferenceManager;

import com.gulshansingh.hackerlivewallpaper.settings.CharacterMode;
import com.gulshansingh.hackerlivewallpaper.settings.Graphemes;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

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
        final List<Float> sizes = new ArrayList<>();
        final List<Boolean> bold = new ArrayList<>();

        @Override
        public void drawText(String text, float x, float y, Paint paint) {
            baselines.add(y);
            sizes.add(paint.getTextSize());
            bold.add(paint.isFakeBoldText());
            colors.add(paint.getColor() & 0xffffff);
            symbols.add(text);
            alpha.add(paint.getAlpha());
        }
    }

    private Capture render(CharacterMode mode, String text) {
        prefs.edit().putString(MODE, mode.id).putString(mode.key, text).apply();
        return capture(column(50000, new Random(42)));
    }

    private BitSequence column(int height, Random random) {
        BitSequence seq =
                new BitSequence(
                        new BitSequence.Style(WallpaperSettings.read(context)), 0, height, random);
        seq.advance(seq.delayNanos());
        seq.y = 36;
        return seq;
    }

    private Capture capture(BitSequence seq) {
        Capture capture = new Capture();
        seq.draw(capture);
        return capture;
    }

    @Test
    public void exactTextKeepsSpacingColorAndDirectionRegardlessOfBitCount() {
        prefs.edit()
                .putBoolean(DEPTH, false)
                .putInt(SIZE, 27)
                .putInt(BITS, 1)
                .putInt(FOREGROUND, 0xff1278ab)
                .apply();
        Capture c = render(CharacterMode.EXACT, "abc");
        assertEquals(Arrays.asList("c", "b", "a"), c.symbols);
        assertEquals(Arrays.asList(36f, 63f, 90f), c.baselines);
        assertEquals(Arrays.asList(0x1278ab, 0x1278ab, 0x1278ab), c.colors);
    }

    @Test
    @Config(sdk = {35, 37})
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void binaryAndMatrixKeepOriginalSpacingAtEverySize() {
        Paint measure = new Paint();
        for (CharacterMode mode :
                new CharacterMode[] {CharacterMode.BINARY, CharacterMode.MATRIX}) {
            prefs.edit().putString(MODE, mode.id).apply();
            for (int size = 10; size <= 100; size++) {
                measure.setTextSize(size);
                prefs.edit().putInt(SIZE, size).apply();
                assertEquals(
                        measure.measureText("0") / 1.5,
                        new BitSequence.TextLayout(WallpaperSettings.read(context)).columnSpacing,
                        0);
            }
        }
    }

    @Test
    @Config(sdk = {35, 37})
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void largerCustomTextNeverPacksMoreColumnsIntoTheSameWidth() {
        for (CharacterMode mode : new CharacterMode[] {CharacterMode.RANDOM, CharacterMode.EXACT}) {
            for (String text : new String[] {"android", "abcdef", "010", "iii", "W猫👩‍👩‍👧‍👧"}) {
                prefs.edit().putString(MODE, mode.id).putString(mode.key, text).apply();
                double previous = 0;
                for (int size = 10; size <= 100; size++) {
                    prefs.edit().putInt(SIZE, size).apply();
                    double spacing =
                            new BitSequence.TextLayout(WallpaperSettings.read(context))
                                    .columnSpacing;
                    assertTrue(mode + " " + text + " at size " + size, spacing >= previous);
                    previous = spacing;
                }
            }
        }
    }

    @Test
    @Config(sdk = 35)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void customSpacingFitsWholeGraphemesWithTheOriginalMinimumGap() {
        Paint measure = new Paint();
        measure.setTextSize(36);
        double minimum = measure.measureText("0") / 1.5;
        for (CharacterMode mode : new CharacterMode[] {CharacterMode.RANDOM, CharacterMode.EXACT}) {
            prefs.edit().putInt(SIZE, 36).putString(MODE, mode.id).apply();
            for (String symbol : new String[] {"i", "0", "a", "W", "猫", "👩‍👩‍👧‍👧"}) {
                prefs.edit().putString(mode.key, "i" + symbol + "i").apply();
                double spacing =
                        new BitSequence.TextLayout(WallpaperSettings.read(context)).columnSpacing;
                assertEquals(Math.max(minimum, Math.ceil(measure.measureText(symbol))), spacing, 0);
            }
        }
    }

    @Test
    public void singleSymbolIsAlwaysTheBrightTip() {
        prefs.edit().putInt(BITS, 1).apply();
        Capture c = render(CharacterMode.RANDOM, "X");
        assertEquals(Arrays.asList("X"), c.symbols);
        assertEquals(Arrays.asList(240), c.alpha);
    }

    @Test
    public void highlightCountAppliesFromTheFrontInEveryMode() {
        prefs.edit().putBoolean(DEPTH, false).putInt(BITS, 6).putInt(SIZE, 40).apply();
        String text = "👩‍👩‍👧‍👧éWXYZ";
        int[] colors = {0xffffff, 0xccffcc, 0x99ff99, 0x66ff66, 0x33ff33};
        for (CharacterMode mode : CharacterMode.values()) {
            prefs.edit().putBoolean(HIGHLIGHT, false).apply();
            Capture normal = render(mode, text);
            assertEquals(6, normal.symbols.size());
            for (int count = 1; count <= 5; count++) {
                prefs.edit().putBoolean(HIGHLIGHT, true).putInt(HIGHLIGHT_COUNT, count).apply();
                Capture lit = render(mode, text);
                assertEquals(normal.symbols, lit.symbols);
                assertEquals(normal.baselines, lit.baselines);
                assertEquals(normal.alpha, lit.alpha);
                assertEquals(normal.sizes, lit.sizes);
                for (int i = 0; i < 6; i++) {
                    assertEquals(0x00ff00, normal.colors.get(i).intValue());
                    int offset = 5 - i;
                    int expected = offset < count ? colors[offset] : 0x00ff00;
                    assertEquals(expected, lit.colors.get(i).intValue());
                }
            }
        }
    }

    @Test
    public void shortTextUsesOnlyAvailableGraphemesWithoutLosingThePreference() {
        prefs.edit().putBoolean(HIGHLIGHT, true).apply();
        Capture shortText = render(CharacterMode.EXACT, "👩‍👩‍👧‍👧é");
        assertEquals(Arrays.asList("é", "👩‍👩‍👧‍👧"), shortText.symbols);
        assertEquals(Arrays.asList(0xccffcc, 0xffffff), shortText.colors);
        assertEquals(5, WallpaperSettings.read(context).highlight().count());
        Capture longer = render(CharacterMode.EXACT, "ABCDEF");
        assertEquals(0x33ff33, longer.colors.get(1).intValue());
    }

    @Test
    @Config(sdk = 35)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void oneHighlightedCharacterHasAWhiteHaloAndKeepsTheTrailGreen() {
        prefs.edit()
                .putBoolean(DEPTH, false)
                .putBoolean(HIGHLIGHT, true)
                .putInt(HIGHLIGHT_COUNT, 1)
                .putInt(FADE, 150)
                .putInt(SIZE, 48)
                .putInt(BITS, 2)
                .apply();
        BitSequence seq = column(144, new Random(42));
        seq.y = 48;
        // Only native graphics implements Paint's fake-bold flag in Robolectric.
        assertEquals(Arrays.asList(false, true), capture(seq).bold);
        Bitmap bitmap = Bitmap.createBitmap(96, 144, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.BLACK);
        seq.draw(new Canvas(bitmap));
        int tail = 0;
        boolean halo = false;
        for (int y = 0; y < bitmap.getHeight(); y++) {
            for (int x = 0; x < bitmap.getWidth(); x++) {
                int pixel = bitmap.getPixel(x, y);
                if (y < 40) {
                    assertEquals(0, Color.red(pixel));
                    tail = Math.max(tail, Color.green(pixel));
                } else if (y > 48
                        && Color.red(pixel) > 5
                        && Color.red(pixel) < 100
                        && Color.green(pixel) == Color.red(pixel)
                        && Color.blue(pixel) == Color.red(pixel)) {
                    halo = true;
                }
            }
        }
        assertEquals(42, tail, 2);
        assertTrue(halo);
    }

    @Test
    @Config(sdk = 35)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void highlightStaysVisibleOnWhiteEvenWithJustOneBit() {
        prefs.edit()
                .putBoolean(DEPTH, false)
                .putInt(FOREGROUND, Color.BLACK)
                .putInt(WallpaperSettings.BACKGROUND, Color.WHITE)
                .putBoolean(HIGHLIGHT, true)
                .putInt(SIZE, 48)
                .putInt(BITS, 1)
                .apply();
        BitSequence seq = column(144, new Random(42));
        seq.y = 48;
        Bitmap bitmap = Bitmap.createBitmap(96, 144, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.WHITE);
        seq.draw(new Canvas(bitmap));
        int darkest = 255;
        for (int y = 0; y < bitmap.getHeight(); y++) {
            for (int x = 0; x < bitmap.getWidth(); x++) {
                darkest = Math.min(darkest, Color.green(bitmap.getPixel(x, y)));
            }
        }
        assertTrue(darkest < 64);
        assertEquals(Arrays.asList(0, 0, 0), render(CharacterMode.EXACT, "ABC").colors);
    }

    @Test
    @Config(sdk = 35)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void highlightedTrailDoesNotDipBelowTheFollowingCharacter() {
        for (int foreground : new int[] {Color.GREEN, Color.WHITE, Color.BLACK}) {
            int background = foreground == Color.BLACK ? Color.WHITE : Color.BLACK;
            prefs.edit()
                    .putBoolean(DEPTH, false)
                    .putInt(SIZE, 36)
                    .putString(MODE, CharacterMode.EXACT.id)
                    .putString(CharacterMode.EXACT.key, "X".repeat(20))
                    .putInt(FOREGROUND, foreground)
                    .putInt(WallpaperSettings.BACKGROUND, background)
                    .putBoolean(HIGHLIGHT, true)
                    .putInt(HIGHLIGHT_COUNT, 5)
                    .apply();
            Bitmap image = Bitmap.createBitmap(48, 720, Bitmap.Config.ARGB_8888);
            image.eraseColor(background);
            column(720, new Random(42)).draw(new Canvas(image));
            double previous = 1;
            for (int row = 14; row < 20; row++) {
                double peak = 1;
                for (int y = row * 36 + 6; y < row * 36 + 34; y++)
                    for (int x = 0; x < 32; x++)
                        peak =
                                Math.max(
                                        peak,
                                        androidx.core.graphics.ColorUtils.calculateContrast(
                                                image.getPixel(x, y), background));
                assertTrue("Contrast dropped at row " + row, peak > previous);
                previous = peak;
            }
        }
    }

    @Test
    public void highlightFollowsTheSelectedColor() {
        prefs.edit()
                .putBoolean(HIGHLIGHT, true)
                .putInt(FOREGROUND, Color.BLUE)
                .putInt(BITS, 6)
                .apply();
        Capture lit = render(CharacterMode.RANDOM, "X");
        assertEquals(
                Arrays.asList(0x0000ff, 0x3333ff, 0x6666ff, 0x9999ff, 0xccccff, 0xffffff),
                lit.colors);
    }

    @Test
    public void clippedTrailNeverGainsAReplacementHighlight() {
        prefs.edit().putBoolean(HIGHLIGHT, true).putBoolean(DEPTH, false).putInt(BITS, 32).apply();
        Capture clipped = capture(column(100, new Random(42)));
        assertFalse(clipped.symbols.isEmpty());
        for (int color : clipped.colors) assertEquals(0x00ff00, color);
        prefs.edit().putInt(BITS, 1).apply();
        assertEquals(Arrays.asList(0xffffff), capture(column(100, new Random(42))).colors);
    }

    @Test
    public void firstGraphemeLeads() {
        Capture c = render(CharacterMode.EXACT, "👩‍👩‍👧‍👧éZ");
        assertEquals(Arrays.asList("Z", "é", "👩‍👩‍👧‍👧"), c.symbols);
        assertEquals(Arrays.asList(80, 160, 240), c.alpha);
    }

    @Test
    public void fadeSpeedShapesOnlyTheTrailInRandomAndExactModes() {
        prefs.edit().putBoolean(DEPTH, false).putInt(BITS, 4).apply();
        for (CharacterMode mode : new CharacterMode[] {CharacterMode.RANDOM, CharacterMode.EXACT}) {
            prefs.edit().putInt(FADE, 25).apply();
            Capture slow = render(mode, "ABCD");
            prefs.edit().putInt(FADE, 100).apply();
            Capture normal = render(mode, "ABCD");
            prefs.edit().putInt(FADE, 150).apply();
            Capture fast = render(mode, "ABCD");
            assertEquals(Arrays.asList(170, 202, 223, 240), slow.alpha);
            assertEquals(Arrays.asList(60, 120, 180, 240), normal.alpha);
            int tailAlpha = mode == CharacterMode.EXACT ? 12 : 7;
            assertEquals(Arrays.asList(tailAlpha, 42, 116, 240), fast.alpha);
            assertEquals(slow.symbols, fast.symbols);
            assertEquals(slow.baselines, fast.baselines);
        }
    }

    @Test
    public void fadeSpeedHasMoreContrastAroundTheLinearDefault() {
        prefs.edit().putInt(BITS, 10).putBoolean(HIGHLIGHT, true).apply();
        int[] speeds = {25, 50, 75, 100, 125, 150};
        int[] midpoints = {202, 182, 155, 120, 80, 42};
        for (int i = 0; i < speeds.length; i++) {
            prefs.edit().putInt(FADE, speeds[i]).apply();
            Capture c = render(CharacterMode.RANDOM, "X");
            assertEquals(midpoints[i], c.alpha.get(4).intValue());
            assertEquals(240, c.alpha.get(9).intValue());
            assertEquals(0xffffff, c.colors.get(9).intValue());
        }
    }

    @Test
    public void longAlpha() {
        Capture c = render(CharacterMode.EXACT, "x".repeat(1000));
        List<Integer> expected = new ArrayList<>();
        for (int i = 1; i <= 1000; i++) {
            int alpha = Math.round(i * 240f / 1000);
            expected.add(Math.max(12, alpha));
        }
        assertEquals(expected, c.alpha);
    }

    @Test
    public void fastFadeKeepsTheOnlyVisibleGraphemeAndTheEntireLongestTrail() {
        prefs.edit().putInt(FADE, 150).putBoolean(DEPTH, false).apply();
        Capture sparse = render(CharacterMode.EXACT, " ".repeat(64) + "X");
        assertEquals("X", sparse.symbols.get(0));
        assertEquals(12, sparse.alpha.get(0).intValue());
        Capture longest = render(CharacterMode.EXACT, "A" + "x".repeat(1022) + "Z");
        assertEquals(1024, longest.symbols.size());
        assertEquals("Z", longest.symbols.get(0));
        assertEquals("A", longest.symbols.get(1023));
        assertEquals(12, longest.alpha.get(0).intValue());
        assertEquals(240, longest.alpha.get(1023).intValue());
        for (int i = 1; i < longest.alpha.size(); i++) {
            assertTrue(longest.alpha.get(i) >= longest.alpha.get(i - 1));
        }
        prefs.edit().putInt(BITS, 32).apply();
        assertEquals(1, render(CharacterMode.RANDOM, "X").alpha.get(0).intValue());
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

    @Test
    public void steppedMovementChangesPositionAndSymbolTogether() {
        prefs.edit()
                .putBoolean(STEPPED, true)
                .putBoolean(DEPTH, false)
                .putInt(BITS, 3)
                .putString(MODE, CharacterMode.RANDOM.id)
                .putString(CharacterMode.RANDOM.key, "ABCD")
                .apply();
        BitSequence seq = column(1000, new CountingRandom());
        assertFalse(seq.advance(99_999_999));
        assertEquals(36, seq.y, 0);
        assertEquals(Arrays.asList("A", "B", "C"), capture(seq).symbols);
        assertEquals(1, seq.nanosUntilUpdate());
        assertTrue(seq.advance(1));
        assertEquals(72, seq.y, 0);
        assertEquals(Arrays.asList("B", "C", "D"), capture(seq).symbols);
        assertTrue(seq.advance(215_000_000));
        assertEquals(144, seq.y, 0);
        assertEquals(Arrays.asList("D", "A", "B"), capture(seq).symbols);
        assertEquals(85_000_000, seq.nanosUntilUpdate());
    }

    @Test
    public void steppedExactTextHoldsBetweenJumpsAndKeepsItsOrder() {
        prefs.edit()
                .putBoolean(STEPPED, true)
                .putBoolean(DEPTH, false)
                .putInt(CHANGE, 50)
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, "ABC")
                .apply();
        BitSequence seq = column(1000, new CountingRandom());
        assertFalse(seq.advance(150_000_000));
        assertEquals(36, seq.y, 0);
        assertTrue(seq.advance(50_000_000));
        assertEquals(108, seq.y, 0);
        assertEquals(Arrays.asList("C", "B", "A"), capture(seq).symbols);
        assertFalse(seq.advance(199_999_999));
        assertEquals(108, seq.y, 0);
    }

    @Test
    public void steppedTravelPreservesFractionalRatesAndDepthOverUnevenFrames() {
        for (int speed : new int[] {50, 100, 137, 200}) {
            prefs.edit()
                    .putBoolean(STEPPED, true)
                    .putBoolean(DEPTH, true)
                    .putInt(FALL, 73)
                    .putInt(CHANGE, speed)
                    .apply();
            CountingRandom random = new CountingRandom();
            BitSequence seq = column(10000, random);
            int initial = random.changes;
            for (int i = 0; i < 100; i++) {
                seq.advance(17_000_000);
                seq.advance(83_000_000);
            }
            assertEquals(speed, random.changes - initial);
            assertEquals(36 + 36 * 73 * Math.pow(.9, 4), seq.y, .0001);
        }
    }

    @Test
    public void independentSpeedEvenWithUnevenFrames() {
        for (int percent : new int[] {50, 100, 137, 200}) {
            prefs.edit().putBoolean(DEPTH, false).putInt(CHANGE, percent).apply();
            BitSequence seq = column(1000, new Random(1));
            for (int i = 0; i < 10; i++) {
                seq.advance(17_000_000);
                seq.advance(83_000_000);
            }
            assertEquals(396, seq.y, 0.0001);
        }
    }

    @Test
    public void fractionalSpeed() {
        prefs.edit().putBoolean(DEPTH, false).putInt(SIZE, 11).putInt(FALL, 55).apply();
        BitSequence seq = column(1000, new Random(1));
        seq.advance(100_000_000);
        assertEquals(42.05, seq.y, 0.0001);
    }

    private static class CountingRandom extends Random {
        int changes;

        @Override
        public int nextInt(int bound) {
            return bound == 6000 ? 500 : changes++ % bound;
        }

        @Override
        public double nextDouble() {
            return 0.5;
        }
    }

    @Test
    public void everyPercentHasADistinctRateIndependentOfFallAndDepth() {
        for (int percent = 50; percent <= 200; percent++) {
            prefs.edit().putInt(CHANGE, percent).putInt(FALL, 175).putBoolean(DEPTH, true).apply();
            CountingRandom random = new CountingRandom();
            BitSequence seq = column(20000, random);
            int initial = random.changes;
            for (int i = 0; i < 100; i++) seq.advance(100_000_000);
            assertEquals(percent, random.changes - initial);
            assertEquals(36 + 6300 * Math.pow(.9, 4), seq.y, .001);
        }
    }

    @Test
    public void randomTrailAdvancesFromTopToBottomOnChangeBoundary() {
        prefs.edit()
                .putString(MODE, CharacterMode.RANDOM.id)
                .putString(CharacterMode.RANDOM.key, "ABCD")
                .putInt(BITS, 3)
                .apply();
        BitSequence seq = column(1000, new CountingRandom());
        seq.advance(99_999_999);
        assertEquals(Arrays.asList("A", "B", "C"), capture(seq).symbols);
        seq.advance(1);
        assertEquals(Arrays.asList("B", "C", "D"), capture(seq).symbols);
        seq.advance(200_000_000);
        assertEquals(Arrays.asList("D", "A", "B"), capture(seq).symbols);
    }

    @Test
    public void previewCannotChangeLiveCharactersStyleOrResetHeight() {
        prefs.edit().putBoolean(DEPTH, false).putInt(BITS, 2).apply();
        BitSequence live = column(1000, new CountingRandom());
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, "X")
                .putInt(FOREGROUND, 0xff123456)
                .putInt(SIZE, 11)
                .apply();
        BitSequence preview = column(100, new CountingRandom());
        live.y = preview.y = 100;
        live.advance(100_000_000);
        preview.advance(100_000_000);
        Capture c = capture(live);
        assertEquals(Arrays.asList("1", "0"), c.symbols);
        assertEquals(Arrays.asList(136f, 172f), c.baselines);
        assertEquals(Arrays.asList(0xff00, 0xff00), c.colors);
        assertEquals(Arrays.asList("X"), capture(preview).symbols);
        preview.advance(200_000_000);
        assertTrue(preview.y < 0);
        assertEquals(136, live.y, 0);
    }

    @Test
    @Config(sdk = 35)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void denseExactTextReusesVisibleSectionsBySizeAndBlur() {
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, "X".repeat(1024))
                .putInt(SIZE, 10)
                .putBoolean(DEPTH, true)
                .apply();
        var style = new BitSequence.Style(WallpaperSettings.read(context));
        class Sections extends Canvas {
            final List<Picture> pictures = new ArrayList<>();

            @Override
            public void drawPicture(Picture picture) {
                pictures.add(picture);
            }

            List<Picture> drawColumn(double depth) {
                pictures.clear();
                Random random =
                        new Random(42) {
                            @Override
                            public double nextDouble() {
                                return (depth - .8) / .2;
                            }
                        };
                BitSequence seq = new BitSequence(style, 0, 2400, random);
                seq.advance(seq.delayNanos());
                seq.y = -5000;
                seq.draw(this);
                return new ArrayList<>(pictures);
            }
        }
        Sections canvas = new Sections();
        List<Picture> normal = canvas.drawColumn(.94);
        assertFalse(normal.isEmpty());
        assertTrue(normal.size() <= 11);
        assertEquals(normal, canvas.drawColumn(.94));
        // All three depths round to 9 px. Each blur must get its own recording.
        List<Picture> slight = canvas.drawColumn(.90);
        List<Picture> blurred = canvas.drawColumn(.86);
        assertFalse(normal.contains(slight.get(0)));
        assertFalse(slight.contains(blurred.get(0)));
        assertEquals(blurred, canvas.drawColumn(.86));
    }

    @Test
    @Config(sdk = 35)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void recordedSectionsMatchDirectTextAcrossBoundaries() {
        String text = "X" + "Ag".repeat(32) + "é😄";
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, text)
                .putInt(SIZE, 16)
                .putBoolean(DEPTH, false)
                .putBoolean(HIGHLIGHT, true)
                .apply();
        String[] symbols = Graphemes.split(text);
        var style = new BitSequence.Style(WallpaperSettings.read(context));
        BitSequence seq = new BitSequence(style, 12, 420, new Random(42));
        seq.advance(seq.delayNanos());
        Bitmap actual = Bitmap.createBitmap(64, 420, Bitmap.Config.ARGB_8888);
        Bitmap expected = Bitmap.createBitmap(64, 420, Bitmap.Config.ARGB_8888);
        Canvas direct = new Canvas(expected);
        Canvas recorded = new Canvas(actual);
        for (float top : new float[] {22, -400.25f, -750, 22}) {
            seq.y = top;
            actual.eraseColor(Color.BLACK);
            expected.eraseColor(Color.BLACK);
            seq.draw(recorded);
            Paint paint = new Paint();
            paint.setColor(Color.GREEN);
            paint.setTextSize(16);
            for (int i = 0; i < symbols.length; i++) {
                int offset = symbols.length - 1 - i;
                if (offset < 5) {
                    int[] colors = {Color.WHITE, 0xffccffcc, 0xff99ff99, 0xff66ff66, 0xff33ff33};
                    int[] glow = {0xf2ffffff, 0x73ffffff, 0x26ffffff};
                    paint.setColor(colors[offset]);
                    paint.setFakeBoldText(offset == 0);
                    if (offset < glow.length) {
                        paint.setShadowLayer(16 * .08f, 0, 0, glow[offset]);
                    }
                }
                paint.setAlpha(Math.max(12, Math.round(240f * (i + 1) / symbols.length)));
                direct.drawText(symbols[symbols.length - 1 - i], 12, top + 16 * i, paint);
            }
            assertTrue("top=" + top, expected.sameAs(actual));
        }
    }

    @Test
    @Config(sdk = 35)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void restylingRecordedTextDropsOldColorsAndKeepsPositions() {
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, "X".repeat(64))
                .putInt(SIZE, 20)
                .putBoolean(DEPTH, false)
                .apply();
        var layout = new BitSequence.TextLayout(WallpaperSettings.read(context));
        var original = new BitSequence.Style(WallpaperSettings.read(context), layout);
        BitSequence seq = new BitSequence(original, 0, 220, new Random(42));
        seq.advance(seq.delayNanos());
        seq.y = 200 - 63 * 20;
        Bitmap before = Bitmap.createBitmap(48, 220, Bitmap.Config.ARGB_8888);
        seq.draw(new Canvas(before));
        prefs.edit()
                .putInt(FOREGROUND, Color.BLUE)
                .putBoolean(HIGHLIGHT, true)
                .putInt(FADE, 125)
                .apply();
        seq.restyle(new BitSequence.Style(WallpaperSettings.read(context), layout));
        Bitmap updated = Bitmap.createBitmap(48, 220, Bitmap.Config.ARGB_8888);
        seq.draw(new Canvas(updated));
        BitSequence fresh = column(220, new Random(42));
        fresh.y = 200 - 63 * 20;
        Bitmap expected = Bitmap.createBitmap(48, 220, Bitmap.Config.ARGB_8888);
        fresh.draw(new Canvas(expected));
        assertFalse(before.sameAs(updated));
        assertTrue(expected.sameAs(updated));
    }

    @Test
    public void longExactTextDrawsOnlyVisibleSliceWithOriginalFade() {
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, "A" + "x".repeat(1023))
                .putBoolean(DEPTH, false)
                .apply();
        BitSequence seq = column(360, new CountingRandom());
        seq.y = 180 - 1023 * 36;
        Capture tip = capture(seq);
        assertTrue(tip.symbols.size() <= 10);
        int last = tip.symbols.size() - 1;
        assertEquals("A", tip.symbols.get(last));
        assertEquals(240, tip.alpha.get(last).intValue());
        seq.y = -512 * 36;
        Capture middle = capture(seq);
        assertTrue(middle.symbols.size() <= 16);
        assertEquals(120, middle.alpha.get(middle.baselines.indexOf(0f)).intValue());
    }

    @Test
    public void staggerWaitsBeforeMovingAndRestartsAfterTailLeaves() {
        prefs.edit().putBoolean(DEPTH, false).apply();
        BitSequence seq =
                new BitSequence(
                        new BitSequence.Style(WallpaperSettings.read(context)),
                        0,
                        100,
                        new CountingRandom());
        assertEquals(500_000_000L, seq.delayNanos());
        assertFalse(seq.advance(450_000_000));
        assertTrue(capture(seq).symbols.isEmpty());
        assertTrue(seq.advance(100_000_000));
        assertEquals(-342, seq.y, .001);
        seq.y = 100;
        seq.advance(250_000_000);
        assertEquals(500_000_000L, seq.delayNanos());
        assertEquals(-360, seq.y, 0);
    }
}
