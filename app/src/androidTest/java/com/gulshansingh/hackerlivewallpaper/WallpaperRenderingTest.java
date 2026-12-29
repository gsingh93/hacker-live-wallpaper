// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.gulshansingh.hackerlivewallpaper.settings.CharacterMode;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Colors;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Highlight;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Motion;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Trail;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Random;

/** Check Android's actual text rasterization without changing the device wallpaper. */
@RunWith(AndroidJUnit4.class)
public class WallpaperRenderingTest {
    private static WallpaperSettings exactText(String text, int size, Highlight highlight) {
        return new WallpaperSettings(
                CharacterMode.EXACT,
                text,
                new Trail(10, size, 100, false),
                new Motion(100, 50, false),
                new Colors(Color.GREEN, Color.BLACK),
                highlight);
    }

    @Test
    public void exactTrailKeepsItsFadeAndMovesBetweenCharacterTicks() {
        WallpaperSettings settings = exactText("XX", 48, new Highlight(false, 5, 5));
        BitSequence column =
                new BitSequence(new BitSequence.Style(settings), 8, 144, new Random(42));
        column.advance(column.delayNanos());
        // Move the two baselines from -96 and -48 to 48 and 96.
        column.advance(150_000_000);
        column.advance(150_000_000);
        Bitmap first = render(column);
        assertEquals(120, brightestGreen(first, 0), 2);
        assertEquals(240, brightestGreen(first, 48), 2);

        column.advance(50_000_000);
        Bitmap moved = render(column);
        // At 480 px/s, the same pixels should appear 24 rows lower after 50 ms.
        assertTrue(
                Bitmap.createBitmap(first, 0, 0, 96, 120)
                        .sameAs(Bitmap.createBitmap(moved, 0, 24, 96, 120)));
    }

    @Test
    public void steppedTextHoldsUntilTheNextJump() {
        WallpaperSettings settings =
                new WallpaperSettings(
                        CharacterMode.EXACT,
                        "X",
                        new Trail(10, 48, 100, false),
                        new Motion(100, 100, true),
                        new Colors(Color.GREEN, Color.BLACK),
                        new Highlight(false, 5, 5));
        BitSequence column =
                new BitSequence(new BitSequence.Style(settings), 8, 144, new Random(42));
        column.advance(column.delayNanos());
        column.advance(200_000_000);
        Bitmap first = render(column);
        assertEquals(240, brightestGreen(first, 0), 2);
        column.advance(99_000_000);
        assertTrue(first.sameAs(render(column)));
        column.advance(1_000_000);
        Bitmap second = render(column);
        assertEquals(0, brightestGreen(second, 0));
        assertTrue(
                Bitmap.createBitmap(first, 0, 0, 96, 96)
                        .sameAs(Bitmap.createBitmap(second, 0, 48, 96, 96)));
    }

    @Test
    public void onlyTheRequestedLeadingCharactersBrighten() {
        for (int count = 1; count <= 5; count++) {
            WallpaperSettings settings = exactText("XXXXXX", 24, new Highlight(true, count, 5));
            BitSequence column =
                    new BitSequence(new BitSequence.Style(settings), 8, 144, new Random(42));
            column.advance(column.delayNanos());
            column.y = 24;
            Bitmap frame = render(column);
            for (int i = 0; i < 6; i++) {
                // Only the highlighted Xs contain red. Ignore the edges of neighboring rows.
                int red = 0;
                for (int y = i * 24 + 6; y < i * 24 + 21; y++) {
                    for (int x = 8; x < 32; x++) {
                        red = Math.max(red, Color.red(frame.getPixel(x, y)));
                    }
                }
                assertEquals("count=" + count + ", row=" + i, i >= 6 - count, red > 10);
            }
        }
    }

    @Test
    public void denseExactTextKeepsItsFadeAtASectionBoundary() {
        WallpaperSettings settings =
                exactText(
                        new String(new char[64]).replace('\0', 'X'),
                        16,
                        new Highlight(false, 5, 5));
        BitSequence column =
                new BitSequence(new BitSequence.Style(settings), 8, 144, new Random(42));
        column.advance(column.delayNanos());
        // The 32nd and 33rd baselines belong to different recordings.
        column.y = 64 - 31 * 16;
        Bitmap first = render(column);
        Bitmap reference = Bitmap.createBitmap(96, 144, Bitmap.Config.ARGB_8888);
        reference.eraseColor(Color.BLACK);
        Canvas canvas = new Canvas(reference);
        Paint paint = new Paint();
        paint.setTextSize(16);
        paint.setColor(Color.GREEN);
        for (int i = 0; i < 64; i++) {
            paint.setAlpha(Math.max(12, Math.round(240f * (i + 1) / 64)));
            canvas.drawText("X", 8, (float) column.y + i * 16, paint);
        }
        assertTrue(reference.sameAs(first));
        column.advance(100_000_000);
        Bitmap moved = render(column);
        assertTrue(
                Bitmap.createBitmap(first, 0, 0, 96, 128)
                        .sameAs(Bitmap.createBitmap(moved, 0, 16, 96, 128)));
    }

    private static Bitmap render(BitSequence column) {
        Bitmap bitmap = Bitmap.createBitmap(96, 144, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.BLACK);
        column.draw(new Canvas(bitmap));
        return bitmap;
    }

    private static int brightestGreen(Bitmap bitmap, int top) {
        int max = 0;
        for (int y = top; y < top + 48; y++) {
            for (int x = 0; x < bitmap.getWidth(); x++) {
                max = Math.max(max, Color.green(bitmap.getPixel(x, y)));
            }
        }
        return max;
    }
}
