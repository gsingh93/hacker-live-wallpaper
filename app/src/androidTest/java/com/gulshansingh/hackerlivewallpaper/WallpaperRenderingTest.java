package com.gulshansingh.hackerlivewallpaper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.gulshansingh.hackerlivewallpaper.settings.CharacterMode;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Random;

/** Check Android's actual text rasterization without changing the device wallpaper. */
@RunWith(AndroidJUnit4.class)
public class WallpaperRenderingTest {
    @Test
    public void exactTrailKeepsItsFadeAndMovesBetweenCharacterTicks() {
        WallpaperSettings settings =
                new WallpaperSettings(
                        CharacterMode.EXACT,
                        "XX",
                        10,
                        48,
                        100,
                        50,
                        100,
                        Color.GREEN,
                        Color.BLACK,
                        false,
                        false);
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
