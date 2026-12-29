// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper;

import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.BACKGROUND;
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
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.read;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.SpannableStringBuilder;

import androidx.preference.PreferenceManager;

import com.gulshansingh.hackerlivewallpaper.settings.CharacterMode;
import com.gulshansingh.hackerlivewallpaper.settings.Graphemes;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Colors;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Highlight;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Motion;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Trail;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {24, 33, 35, 36, 37})
public class BitSequenceStyleTest {

    private Context context;
    private SharedPreferences prefs;

    @Before
    public void setup() {
        context = RuntimeEnvironment.getApplication();
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit().clear().apply();
    }

    private WallpaperSettings read() {
        return WallpaperSettings.read(context);
    }

    @Test
    public void defaults() {
        assertEquals(
                new WallpaperSettings(
                        CharacterMode.BINARY,
                        "01",
                        new Trail(10, 36, 100, true),
                        new Motion(100, 100, false),
                        new Colors(0xff00ff00, 0xff000000),
                        new Highlight(false, 5, 5)),
                read());
    }

    @Test
    public void repairRoundTripsDistinctSettingsWithoutChangingCustomText() {
        prefs.edit()
                .putString(MODE, CharacterMode.RANDOM.id)
                .putString(CharacterMode.RANDOM.key, "ΩB")
                .putInt(BITS, 11)
                .putInt(SIZE, 28)
                .putInt(FADE, 80)
                .putBoolean(DEPTH, false)
                .putInt(FALL, 76)
                .putInt(CHANGE, 144)
                .putBoolean(STEPPED, true)
                .putInt(FOREGROUND, 0xff102030)
                .putInt(BACKGROUND, 0xff405060)
                .putBoolean(HIGHLIGHT, true)
                .putInt(HIGHLIGHT_COUNT, 3)
                .apply();
        var original = prefs.getAll();
        // Force a write of the whole snapshot by stripping the foreground alpha.
        prefs.edit().putInt(FOREGROUND, 0x102030).apply();
        WallpaperSettings.repair(context);
        assertEquals(original, prefs.getAll());
        assertEquals(new Trail(11, 28, 80, false), read().trail());
        assertEquals(new Motion(76, 144, true), read().motion());
        assertEquals(new Colors(0xff102030, 0xff405060), read().colors());
        assertEquals(new Highlight(true, 3, 5), read().highlight());
        assertEquals("ΩB", read().text());
    }

    @Test
    public void legacy() {
        prefs.edit().putString(MODE, "Custom").putString(CharacterMode.RANDOM.key, " ab ").apply();
        assertEquals(" ab ", read().text());
        assertEquals("Custom", prefs.getString(MODE, null));
        WallpaperSettings.repair(context);
        assertEquals(CharacterMode.RANDOM.id, prefs.getString(MODE, null));
    }

    @Test
    public void unknown() {
        prefs.edit().putString(MODE, "unknown").apply();
        assertEquals(CharacterMode.BINARY, read().mode());
    }

    @Test
    public void invalidTypes() {
        prefs.edit()
                .putString(BITS, "x")
                .putBoolean(SIZE, false)
                .putString(FADE, "invalid")
                .putString(STEPPED, "true")
                .putInt(DEPTH, 0)
                .putString(HIGHLIGHT, "true")
                .putString(HIGHLIGHT_COUNT, "4")
                .putString(FOREGROUND, "red")
                .putInt(CharacterMode.EXACT.key, 12)
                .putInt(MODE, 1)
                .apply();
        defaults();
        assertEquals("x", prefs.getString(BITS, null));
        WallpaperSettings.repair(context);
        assertFalse(prefs.contains(CharacterMode.EXACT.key));
        assertFalse(prefs.getBoolean(STEPPED, true));
        assertTrue(prefs.getBoolean(DEPTH, false));
        assertFalse(prefs.getBoolean(HIGHLIGHT, true));
        assertEquals(5, prefs.getInt(HIGHLIGHT_COUNT, 0));
        assertEquals(10, prefs.getInt(BITS, 0));
        assertEquals(100, prefs.getInt(FADE, 0));
    }

    @Test
    public void clampsRanges() {
        prefs.edit().putInt(BITS, 0).putInt(SIZE, 999).putInt(FALL, 0).putInt(CHANGE, 201).apply();
        WallpaperSettings s = read();
        assertEquals(1, s.trail().numBits());
        assertEquals(100, s.trail().textSize());
        assertEquals(50, s.motion().fallingSpeed());
        assertEquals(200, s.motion().changeBitSpeed());
        prefs.edit().putInt(FADE, 24).apply();
        assertEquals(25, read().trail().fadeSpeed());
        prefs.edit().putInt(FADE, 151).apply();
        WallpaperSettings.repair(context);
        assertEquals(150, prefs.getInt(FADE, 0));
    }

    @Test
    public void highlightBlendUsesTheMaximumEvenForShorterSelections() {
        Highlight highlight = new Highlight(true, 2, 4);
        assertEquals(1f, highlight.blendAt(0), 0f);
        assertEquals(.75f, highlight.blendAt(1), 0f);
    }

    @Test
    public void highlightCountIsRepairedIndependentlyOfTheSwitch() {
        prefs.edit().putBoolean(HIGHLIGHT, true).apply();
        WallpaperSettings.repair(context);
        assertTrue(read().highlight().enabled());
        assertEquals(5, prefs.getInt(HIGHLIGHT_COUNT, 0));
        prefs.edit().putInt(HIGHLIGHT_COUNT, 0).apply();
        WallpaperSettings.repair(context);
        assertEquals(1, prefs.getInt(HIGHLIGHT_COUNT, 0));
        prefs.edit().putInt(HIGHLIGHT_COUNT, 99).apply();
        WallpaperSettings.repair(context);
        assertEquals(5, prefs.getInt(HIGHLIGHT_COUNT, 0));
        assertTrue(read().highlight().enabled());
    }

    @Test
    public void opaqueColors() {
        prefs.edit().putInt(FOREGROUND, 0x123456).putInt(BACKGROUND, 0xab123456).apply();
        assertEquals(0xff123456, read().colors().foreground());
        assertEquals(0xff123456, read().colors().background());
    }

    @Test
    public void invalidCustom() {
        for (String text : new String[] {"", "  ", "\u00a0\u200b\u200d\ufe0f"}) {
            prefs.edit()
                    .putString(MODE, CharacterMode.RANDOM.id)
                    .putString(CharacterMode.RANDOM.key, text)
                    .apply();
            BitSequence.Style style = new BitSequence.Style(read());
            assertEquals(CharacterMode.BINARY, style.settings.mode());
            assertEquals("01", style.settings.text());
        }
    }

    @Test
    public void joinedEmoji() {
        assertArrayEquals(
                new String[] {"👩‍👩‍👧‍👧", "é", "😄"}, Graphemes.split("👩‍👩‍👧‍👧é😄"));
    }

    @Test
    public void limitWholeClusters() {
        String prefix = "x".repeat(1023);
        for (String tail : new String[] {"👩‍👩‍👧‍👧", "é", "😄"}) {
            String text = prefix + tail;
            prefs.edit()
                    .putString(MODE, CharacterMode.EXACT.id)
                    .putString(CharacterMode.EXACT.key, text)
                    .apply();
            assertEquals(prefix, read().text());
            assertEquals(text, prefs.getString(CharacterMode.EXACT.key, null));
        }
    }

    @Test
    public void rejectedPastePreservesSelectionAndDeletionWorks() {
        SpannableStringBuilder buffer = new SpannableStringBuilder("x".repeat(1023) + "a");
        buffer.setFilters(new android.text.InputFilter[] {Graphemes.FILTER});
        buffer.replace(1023, 1024, "😄");
        assertEquals("x".repeat(1023) + "a", buffer.toString());
        buffer.delete(1023, 1024);
        assertEquals(1023, buffer.length());
    }

    @Test
    public void joinerDoesNotMergeOrdinaryText() {
        assertArrayEquals(new String[] {"A\u200d", "B"}, Graphemes.split("A\u200dB"));
        assertArrayEquals(new String[] {"A\u200d", "👩"}, Graphemes.split("A\u200d👩"));
        assertEquals("A\u200d", Graphemes.limit("A\u200dB", 2));
        assertArrayEquals(
                new String[] {"👩🏽‍💻", "👩‍👩‍👧‍👧"}, Graphemes.split("👩🏽‍💻👩‍👩‍👧‍👧"));
    }

    @Test
    public void brailleBlankAloneIsInvisible() {
        assertFalse(Graphemes.visible(" \u2800\u200d"));
        assertTrue(Graphemes.visible("\u2800⠁"));
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, "\u2800")
                .apply();
        assertEquals(CharacterMode.BINARY, read().mode());
    }
}
