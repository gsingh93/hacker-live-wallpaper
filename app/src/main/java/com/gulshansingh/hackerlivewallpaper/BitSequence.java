// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper;

import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Picture;
import android.util.SparseArray;

import androidx.core.graphics.ColorUtils;

import com.gulshansingh.hackerlivewallpaper.settings.CharacterMode;
import com.gulshansingh.hackerlivewallpaper.settings.Graphemes;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;

/**
 * A single column, advanced and drawn only by its owning wallpaper engine.
 *
 * @author Violet Sorelle
 */
final class BitSequence {
    // Keep even the faintest exact-text glyph at about 5% opacity.
    private static final int MIN_EXACT_ALPHA = 12;
    private static final int SECTION_SIZE = 32;

    // At 100%, a new symbol enters every 100 ms. Keep the fractional phase between frames.
    private static final long CHANGE_UNITS = 100_000_000L * 100;

    /** Text and spacing stay fixed while the engine restyles its existing columns. */
    static final class TextLayout {
        private final String[] symbols;
        final double columnSpacing;

        TextLayout(WallpaperSettings settings) {
            symbols = Graphemes.split(settings.text());
            Paint measure = new Paint();
            measure.setTextSize(settings.trail().textSize());
            // Keep the original fractional spacing for Binary and Matrix.
            double spacing = Math.max(1.0, measure.measureText("0") / 1.5);
            if (settings.mode().custom()) {
                // A one-pixel difference from "0" must not switch the entire density rule.
                // Allow a full advance for each distinct grapheme, including joined emoji.
                for (String symbol : new HashSet<>(Arrays.asList(symbols)))
                    spacing = Math.max(spacing, Math.ceil(measure.measureText(symbol)));
            }
            columnSpacing = spacing;
        }
    }

    /** Computed once per surface configuration and shared only within that engine. */
    static final class Style {
        private static final Paint[] NO_HIGHLIGHTS = new Paint[0];
        private static final int[] GLOW_ALPHA = {242, 115, 38}; // 95%, 45%, 15%

        final WallpaperSettings settings;
        final TextLayout layout;
        private final int[] alpha;
        private final SparseArray<Paint[]> highlights;
        private final boolean darkHighlight;
        private final SparseArray<Picture[]> sections;
        private final BlurMaskFilter blur = new BlurMaskFilter(3, BlurMaskFilter.Blur.NORMAL);
        private final BlurMaskFilter slightBlur = new BlurMaskFilter(2, BlurMaskFilter.Blur.NORMAL);

        Style(WallpaperSettings settings) {
            this(settings, new TextLayout(settings));
        }

        Style(WallpaperSettings settings, TextLayout layout) {
            this.layout = layout;
            this.settings = settings;
            highlights = settings.highlight().enabled() ? new SparseArray<>() : null;
            // Keep the white glow on dark backgrounds, but give light backgrounds a dark tip.
            darkHighlight =
                    settings.highlight().enabled()
                            && ColorUtils.calculateContrast(
                                            Color.WHITE, settings.colors().background())
                                    < 3.0;
            int length =
                    settings.mode() == CharacterMode.EXACT
                            ? layout.symbols.length
                            : settings.trail().numBits();
            // Limit recording to dense exact text. Other modes draw directly as before.
            sections =
                    settings.mode() == CharacterMode.EXACT
                                    && length >= 2 * SECTION_SIZE
                                    && settings.trail().textSize() <= 24
                            ? new SparseArray<>()
                            : null;
            alpha = new int[length];
            // Shape the trail once. Its tip stays bright and its length and timing never change.
            // Double the exponent every 37.5 points. This keeps 25% at 0.25 and 100% linear.
            double exponent = Math.pow(2.0, (settings.trail().fadeSpeed() - 100) / 37.5);
            int minAlpha = settings.mode() == CharacterMode.EXACT ? MIN_EXACT_ALPHA : 1;
            for (int i = 0; i < length; i++) {
                double position = (i + 1.0) / length;
                int opacity =
                        settings.trail().fadeSpeed() == 100
                                ? Math.round(240f * (i + 1) / length)
                                : (int) Math.round(240 * Math.pow(position, exponent));
                alpha[i] = Math.max(minAlpha, opacity);
            }
        }

        // Blend toward the tip from the actual trail color. A fixed gray can dim bright trails.
        private int highlightColor(int offset) {
            int tip = darkHighlight ? Color.BLACK : Color.WHITE;
            return ColorUtils.blendARGB(
                    settings.colors().foreground(), tip, settings.highlight().blendAt(offset));
        }

        // Each offset has a fixed opacity. Reuse the paints without mutating them during drawing.
        private Paint[] highlightsFor(int key, Paint base) {
            if (highlights == null) return NO_HIGHLIGHTS;
            Paint[] result = highlights.get(key);
            if (result != null) return result;
            result = new Paint[Math.min(settings.highlight().count(), alpha.length)];
            for (int i = 0; i < result.length; i++) {
                Paint glyph = new Paint();
                glyph.setTextSize(base.getTextSize());
                glyph.setMaskFilter(base.getMaskFilter());
                glyph.setColor(highlightColor(i));
                glyph.setAlpha(alpha[alpha.length - 1 - i]);
                glyph.setFakeBoldText(i == 0);
                if (i < GLOW_ALPHA.length) {
                    int glow = ColorUtils.setAlphaComponent(highlightColor(0), GLOW_ALPHA[i]);
                    glyph.setShadowLayer(base.getTextSize() * .08f, 0, 0, glow);
                }
                result[i] = glyph;
            }
            highlights.put(key, result);
            return result;
        }

        // Columns of the same size and blur can replay the same immutable drawing commands.
        private Picture[] sectionsFor(int key) {
            if (sections == null) return null;
            Picture[] result = sections.get(key);
            if (result == null) {
                result = new Picture[(alpha.length + SECTION_SIZE - 1) / SECTION_SIZE];
                sections.put(key, result);
            }
            return result;
        }
    }

    private Style style;
    private final int x;
    private final int height;
    private final Random random;
    private final Paint paint = new Paint();
    private Paint[] highlights;
    // Random columns use a circular buffer. Exact columns index the shared text in reverse.
    private final String[] trail;
    private Picture[] sections;
    private int first;
    private long changePhase;
    private long delayNanos;
    private int spacing;
    private int blurLevel;
    private double pixelsPerSecond;
    private int margin;
    double y;

    BitSequence(Style style, int x, int height, Random random) {
        this.style = style;
        this.x = x;
        this.height = height;
        this.random = random;
        if (style.settings.mode() == CharacterMode.EXACT) {
            trail = null;
        } else {
            trail = new String[style.alpha.length];
            for (int i = 0; i < trail.length; i++) trail[i] = nextSymbol();
        }
        reset();
    }

    private String nextSymbol() {
        String[] symbols = style.layout.symbols;
        return symbols[random.nextInt(symbols.length)];
    }

    private void reset() {
        WallpaperSettings settings = style.settings;
        delayNanos = random.nextInt(6000) * 1_000_000L;
        double depth = settings.trail().depth() ? 0.8 + random.nextDouble() * 0.2 : 1.0;
        spacing = (int) Math.round(settings.trail().textSize() * depth);
        pixelsPerSecond =
                settings.trail().textSize()
                        * settings.motion().fallingSpeed()
                        / 10.0
                        * Math.pow(depth, 4);
        blurLevel = depth > .93 ? 0 : depth > .87 ? 1 : 2;
        restyle(style);
        // Allow for glyph overhang, fallback fonts and the blur around the baseline.
        margin = 2 * spacing + 9;
        y = -spacing * style.alpha.length;
        changePhase = 0;
    }

    // Keep the trail and clocks, but replace all paints and recorded text tied to the old palette.
    void restyle(Style next) {
        style = next;
        paint.setColor(style.settings.colors().foreground());
        paint.setTextSize(spacing);
        paint.setMaskFilter(blurLevel == 0 ? null : blurLevel == 1 ? style.slightBlur : style.blur);
        int key = spacing * 3 + blurLevel;
        sections = style.sectionsFor(key);
        highlights = style.highlightsFor(key, paint);
    }

    long delayNanos() {
        return delayNanos;
    }

    long nanosUntilUpdate() {
        if (!style.settings.motion().stepped()) return delayNanos;
        return delayNanos + (CHANGE_UNITS - changePhase) / style.settings.motion().changeBitSpeed();
    }

    /** Returns true when the surface may need repainting, including when the tail leaves. */
    boolean advance(long elapsedNanos) {
        if (elapsedNanos <= delayNanos) {
            delayNanos -= elapsedNanos;
            return false;
        }
        elapsedNanos -= delayNanos;
        delayNanos = 0;
        // A step and its symbol change share one clock, including any partial interval.
        boolean stepped = style.settings.motion().stepped();
        int speed = style.settings.motion().changeBitSpeed();
        long changes = 0;
        if (trail != null || stepped) {
            changePhase += elapsedNanos * speed;
            changes = changePhase / CHANGE_UNITS;
            changePhase %= CHANGE_UNITS;
        }
        if (stepped && changes == 0) return false;

        long previousPixel = Math.round(y);
        double travelNanos = stepped ? changes * (double) CHANGE_UNITS / speed : elapsedNanos;
        y += pixelsPerSecond * travelNanos / 1_000_000_000.0;
        if (y > height + margin) {
            reset();
            return true;
        }
        if (trail == null || changes == 0) return previousPixel != Math.round(y);
        for (long i = 0; i < changes; i++) {
            trail[first] = nextSymbol();
            first = (first + 1) % trail.length;
        }
        return true;
    }

    void draw(Canvas canvas) {
        if (delayNanos > 0) return;
        int length = style.alpha.length;
        // Keep the full-column indices so clipping never changes the fade or character order.
        int start = Math.max(0, (int) Math.ceil((-margin - y) / spacing));
        int end = Math.min(length, (int) Math.floor((height + margin - y) / spacing) + 1);
        if (sections == null) {
            drawRange(canvas, start, end, x, y);
            return;
        }
        for (int first = start - start % SECTION_SIZE; first < end; first += SECTION_SIZE) {
            int index = first / SECTION_SIZE;
            Picture section = sections[index];
            if (section == null) {
                // Record lazily as the section enters the surface. Preserve overhang and glow.
                section = new Picture();
                Canvas recording =
                        section.beginRecording(3 * margin, SECTION_SIZE * spacing + 2 * margin);
                drawRange(
                        recording,
                        first,
                        Math.min(first + SECTION_SIZE, length),
                        margin,
                        margin - first * spacing);
                section.endRecording();
                sections[index] = section;
            }
            int save = canvas.save();
            canvas.translate(x - margin, (float) (y + first * spacing - margin));
            canvas.drawPicture(section);
            canvas.restoreToCount(save);
        }
    }

    private void drawRange(Canvas canvas, int start, int end, int left, double top) {
        int length = style.alpha.length;
        for (int i = start; i < end; i++) {
            String symbol =
                    trail == null
                            ? style.layout.symbols[length - 1 - i]
                            : trail[(first + i) % length];
            int offset = length - 1 - i;
            Paint glyph;
            if (offset < highlights.length) {
                glyph = highlights[offset];
            } else {
                paint.setAlpha(style.alpha[i]);
                glyph = paint;
            }
            canvas.drawText(symbol, left, (float) (top + i * spacing), glyph);
        }
    }
}
