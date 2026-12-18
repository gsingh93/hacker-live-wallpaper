package com.gulshansingh.hackerlivewallpaper;

import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.BlurMaskFilter.Blur;
import android.graphics.Canvas;
import android.graphics.Paint;

import com.gulshansingh.hackerlivewallpaper.settings.CharacterMode;
import com.gulshansingh.hackerlivewallpaper.settings.Graphemes;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings;

import java.util.ArrayDeque;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * One falling column of graphemes. Random modes replace the top symbol with a new symbol at
 * the bottom on each tick. Exact text keeps its order with the first grapheme at the bottom.
 * The column starts above its surface and resets after the last glyph passes the bottom.
 *
 * @author Violet Sorelle
 */
public class BitSequence {

    /** Mask for blurred text */
    private static final BlurMaskFilter blurFilter = new BlurMaskFilter(3, Blur.NORMAL);

    /** Mask for slightly blurred text */
    private static final BlurMaskFilter slightBlurFilter = new BlurMaskFilter(2, Blur.NORMAL);

    /** Mask for regular text */
    private static final BlurMaskFilter regularFilter = null;

    /** Height of the surface that owns this column, in pixels. */
    private final int height;

    /** Graphemes in drawing order, from top to bottom. */
    private final ArrayDeque<String> bits = new ArrayDeque<>();

    /** A variable used for all operations needing random numbers */
    private final Random r = new Random();

    /** The scheduled operation for changing a bit and shifting downwards */
    private ScheduledFuture<?> future;

    /** Horizontal position in surface pixels. */
    final float x;

    float y;

    /** True when the BitSequence should be paused */
    private boolean pause = false;

    private static final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor();

    /** The characters to use in the sequence */
    private static volatile String[] symbols = null;

    /** Describes the style of the sequence */
    private final Style style = new Style();

    private static volatile boolean isRandom = true;

    public static class Style {
        /** Milliseconds between character changes at 100% speed. */
        private static final int DEFAULT_CHANGE_BIT_SPEED = 100;

        /** The maximum alpha a bit can have */
        private static final int MAX_ALPHA = 240;

        private static int changeBitSpeed;
        private static int numBits;
        private static int color;
        private static int defaultTextSize;
        private static float defaultFallingSpeed;
        private static boolean depthEnabled;

        private static int initialY;

        private int textSize;
        private float fallingSpeed;
        private BlurMaskFilter maskFilter;

        private final Paint paint = new Paint();

        private static void initParameters(WallpaperSettings settings) {
            isRandom = settings.mode() != CharacterMode.EXACT;
            symbols = Graphemes.split(settings.text());
            numBits = isRandom ? settings.numBits() : symbols.length;
            color = settings.foreground();
            defaultTextSize = settings.textSize();
            changeBitSpeed = DEFAULT_CHANGE_BIT_SPEED * 100 / settings.changeBitSpeed();
            // Scale the displacement by the actual (integer) scheduler interval.
            defaultFallingSpeed =
                    defaultTextSize
                            * settings.fallingSpeed()
                            / 100f
                            * changeBitSpeed
                            / DEFAULT_CHANGE_BIT_SPEED;
            depthEnabled = settings.depth();
            initialY = -defaultTextSize * numBits;
        }

        public Style() {
            paint.setColor(color);
        }

        public void createPaint() {
            paint.setTextSize(textSize);
            paint.setMaskFilter(maskFilter);
        }
    }

    /** Reposition above the surface, choose depth and restart the timer if active. */
    private synchronized void reset() {
        y = Style.initialY;
        setDepth();
        style.createPaint();
        if (!pause) scheduleThread();
    }

    /** Advance one step and reset once the top baseline passes the surface. */
    private synchronized void tick() {
        if (pause) return;
        changeBit();
        y += style.fallingSpeed;
        if (y > height) reset();
    }

    private void setDepth() {
        if (!Style.depthEnabled) {
            style.maskFilter = regularFilter;
            style.textSize = Style.defaultTextSize;
            style.fallingSpeed = Style.defaultFallingSpeed;
        } else {
            double factor = r.nextDouble() * (1 - .8) + .8;
            style.textSize = (int) Math.round(Style.defaultTextSize * factor);
            style.fallingSpeed = (float) (Style.defaultFallingSpeed * Math.pow(factor, 4));

            if (factor > .93) {
                style.maskFilter = regularFilter;
            } else if (factor <= .93 && factor >= .87) {
                style.maskFilter = slightBlurFilter;
            } else {
                style.maskFilter = blurFilter;
            }
        }
    }

    /** Read the shared style and character set used to build columns. */
    public static synchronized void configure(Context context) {
        Style.initParameters(WallpaperSettings.read(context));
    }

    public BitSequence(int x, int height) {
        this.height = height;
        synchronized (BitSequence.class) {
            for (int i = 0; i < Style.numBits; i++) {
                if (isRandom) bits.add(getRandomBit(r));
                else bits.addFirst(symbols[i]);
            }
        }
        this.x = x;
        reset();
    }

    /** Pauses the BitSequence by cancelling the ScheduledFuture */
    public synchronized void pause() {
        if (!pause) {
            if (future != null) {
                future.cancel(false);
            }
            pause = true;
        }
    }

    public void stop() {
        pause();
    }

    /** Resume a falling column immediately or stagger its entrance near the top. */
    public synchronized void unpause() {
        if (pause) {
            if (y <= Style.initialY + style.textSize || y > height) {
                scheduleThread();
            } else {
                scheduleThread(0);
            }
            pause = false;
        }
    }

    /** Stagger column starts by a random delay of less than six seconds. */
    private void scheduleThread() {
        scheduleThread(r.nextInt(6000));
    }

    /** Replace the periodic task. The initial delay is in milliseconds. */
    private void scheduleThread(int delay) {
        if (future != null) future.cancel(false);
        future =
                scheduler.scheduleAtFixedRate(
                        this::tick, delay, Style.changeBitSpeed, TimeUnit.MILLISECONDS);
    }

    /** Advance the symbols in random modes. Exact text stays fixed. */
    private synchronized void changeBit() {
        if (isRandom) {
            bits.removeFirst();
            bits.addLast(getRandomBit(r));
        }
    }

    /** Choose one complete grapheme from the configured character set. */
    private String getRandomBit(Random r) {
        String[] available = symbols;
        return available[r.nextInt(available.length)];
    }

    /** Measure the digit zero at the configured text size for horizontal spacing. */
    public static float getWidth() {
        Paint paint = new Paint();
        paint.setTextSize(Style.defaultTextSize);
        return paint.measureText("0");
    }

    /** Draw from top to bottom, increasing opacity toward the leading glyph. */
    public synchronized void draw(Canvas canvas) {
        Paint paint = style.paint;
        float bitY = y;
        int index = 0;
        for (String bit : bits) {
            paint.setAlpha(Math.round(Style.MAX_ALPHA * (float) ++index / bits.size()));
            canvas.drawText(bit, x, bitY, paint);
            bitY += style.textSize;
        }
    }
}
