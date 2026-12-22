package com.gulshansingh.hackerlivewallpaper;

import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import androidx.core.graphics.ColorUtils;

import com.gulshansingh.hackerlivewallpaper.settings.CharacterMode;
import com.gulshansingh.hackerlivewallpaper.settings.Graphemes;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings;

import java.util.Random;

/**
 * A single column, advanced and drawn only by its owning wallpaper engine.
 *
 * @author Violet Sorelle
 */
final class BitSequence {
    // Keep even the faintest exact-text glyph at about 5% opacity.
    private static final int MIN_EXACT_ALPHA = 12;

    // At 100%, a new symbol enters every 100 ms. Keep the fractional phase between frames.
    private static final long CHANGE_UNITS = 100_000_000L * 100;

    /** Computed once per surface configuration and shared only within that engine. */
    static final class Style {
        final WallpaperSettings settings;
        final float columnWidth;
        private final String[] symbols;
        private final int[] alpha;
        private final BlurMaskFilter blur = new BlurMaskFilter(3, BlurMaskFilter.Blur.NORMAL);
        private final BlurMaskFilter slightBlur = new BlurMaskFilter(2, BlurMaskFilter.Blur.NORMAL);

        Style(WallpaperSettings settings) {
            this.settings = settings;
            symbols = Graphemes.split(settings.text());
            int length =
                    settings.mode() == CharacterMode.EXACT ? symbols.length : settings.numBits();
            alpha = new int[length];
            // Shape the trail once. Its tip stays bright and its length and timing never change.
            double exponent = settings.fadeSpeed() / 100.0;
            for (int i = 0; i < length; i++) {
                double position = (i + 1.0) / length;
                int opacity =
                        settings.fadeSpeed() == 100
                                ? Math.round(240f * (i + 1) / length)
                                : (int) Math.round(240 * Math.pow(position, exponent));
                alpha[i] =
                        settings.mode() == CharacterMode.EXACT
                                ? Math.max(MIN_EXACT_ALPHA, opacity)
                                : opacity;
            }
            Paint measure = new Paint();
            measure.setTextSize(settings.textSize());
            columnWidth = measure.measureText("0");
        }
    }

    private final Style style;
    private final int x;
    private final int height;
    private final Random random;
    private final Paint paint = new Paint();
    private final Paint tipPaint;
    // Random columns use a circular buffer. Exact columns index the shared text in reverse.
    private final String[] trail;
    private int first;
    private long changePhase;
    private long delayNanos;
    private int spacing;
    private double pixelsPerSecond;
    private int margin;
    double y;

    BitSequence(Style style, int x, int height, Random random) {
        this.style = style;
        this.x = x;
        this.height = height;
        this.random = random;
        paint.setColor(style.settings.foreground());
        tipPaint = style.settings.highlight() ? new Paint() : null;
        if (tipPaint != null) {
            tipPaint.setColor(ColorUtils.blendARGB(style.settings.foreground(), Color.WHITE, .5f));
            tipPaint.setFakeBoldText(true);
        }
        if (style.settings.mode() == CharacterMode.EXACT) {
            trail = null;
        } else {
            trail = new String[style.alpha.length];
            for (int i = 0; i < trail.length; i++) trail[i] = nextSymbol();
        }
        reset();
    }

    private String nextSymbol() {
        return style.symbols[random.nextInt(style.symbols.length)];
    }

    private void reset() {
        WallpaperSettings settings = style.settings;
        delayNanos = random.nextInt(6000) * 1_000_000L;
        double depth = settings.depth() ? 0.8 + random.nextDouble() * 0.2 : 1.0;
        spacing = (int) Math.round(settings.textSize() * depth);
        pixelsPerSecond = settings.textSize() * settings.fallingSpeed() / 10.0 * Math.pow(depth, 4);
        paint.setTextSize(spacing);
        paint.setMaskFilter(depth > .93 ? null : depth > .87 ? style.slightBlur : style.blur);
        if (tipPaint != null) {
            tipPaint.setTextSize(spacing * 1.1f);
            tipPaint.setMaskFilter(paint.getMaskFilter());
            tipPaint.setShadowLayer(spacing * .12f, 0, 0, 0xb3ffffff);
        }
        // Allow for glyph overhang, fallback fonts and the blur around the baseline.
        margin = 2 * spacing + 9;
        y = -spacing * style.alpha.length;
        changePhase = 0;
    }

    long delayNanos() {
        return delayNanos;
    }

    /** Returns true when the surface may need repainting, including when the tail leaves. */
    boolean advance(long elapsedNanos) {
        if (elapsedNanos <= delayNanos) {
            delayNanos -= elapsedNanos;
            return false;
        }
        elapsedNanos -= delayNanos;
        delayNanos = 0;
        long previousPixel = Math.round(y);
        y += pixelsPerSecond * elapsedNanos / 1_000_000_000.0;
        if (y > height + margin) {
            reset();
            return true;
        }
        boolean changed = previousPixel != Math.round(y);
        if (trail != null) {
            changePhase += elapsedNanos * style.settings.changeBitSpeed();
            while (changePhase >= CHANGE_UNITS) {
                changed = true;
                changePhase -= CHANGE_UNITS;
                trail[first] = nextSymbol();
                first = (first + 1) % trail.length;
            }
        }
        return changed;
    }

    void draw(Canvas canvas) {
        if (delayNanos > 0) return;
        int length = style.alpha.length;
        // Keep the full-column indices so clipping never changes the fade or character order.
        int start = Math.max(0, (int) Math.ceil((-margin - y) / spacing));
        int end = Math.min(length, (int) Math.floor((height + margin - y) / spacing) + 1);
        for (int i = start; i < end; i++) {
            String symbol =
                    trail == null ? style.symbols[length - 1 - i] : trail[(first + i) % length];
            Paint glyph = tipPaint != null && i == length - 1 ? tipPaint : paint;
            glyph.setAlpha(style.alpha[i]);
            canvas.drawText(symbol, x, (float) (y + i * spacing), glyph);
        }
    }
}
