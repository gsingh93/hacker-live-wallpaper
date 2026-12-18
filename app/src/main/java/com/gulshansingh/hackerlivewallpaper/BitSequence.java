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
 * A class that stores a list of bits. The first bit is removed and a new bit is appended at a fixed
 * interval. Calling the draw method of displays the bit sequence vertically on the screen. Every
 * time a bit is changed, the position of the sequence on the screen will be shifted downward.
 * Moving past the bottom of the screen will cause the sequence to be placed above the screen
 *
 * @author Violet Sorelle
 */
public class BitSequence {

    /** The Mask to use for blurred text */
    private static final BlurMaskFilter blurFilter = new BlurMaskFilter(3, Blur.NORMAL);

    /** The Mask to use for slightly blurred text */
    private static final BlurMaskFilter slightBlurFilter = new BlurMaskFilter(2, Blur.NORMAL);

    /** The Mask to use for regular text */
    private static final BlurMaskFilter regularFilter = null;

    /** The height of the screen */
    private final int height;

    /** The bits this sequence stores */
    private final ArrayDeque<String> bits = new ArrayDeque<>();

    /** A variable used for all operations needing random numbers */
    private final Random r = new Random();

    /** The scheduled operation for changing a bit and shifting downwards */
    private ScheduledFuture<?> future;

    /** The position to draw the sequence at on the screen */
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
        /** The default speed at which bits should be changed */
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

    /**
     * Resets the sequence by repositioning it, resetting its visual characteristics, and
     * rescheduling the thread
     */
    private synchronized void reset() {
        y = Style.initialY;
        setDepth();
        style.createPaint();
        if (!pause) scheduleThread();
    }

    /** A runnable that changes the bit, moves the sequence down, and reschedules its execution */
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

    /**
     * Configures any BitSequences parameters requiring the application context
     *
     * @param context the application context
     */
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

    /**
     * Unpauses the BitSequence by scheduling BitSequences on the screen to immediately start, and
     * scheduling BitSequences off the screen to start after some delay
     */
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

    /**
     * Schedules the changeBitRunnable with a random delay less than 6000 milliseconds, cancelling
     * the previous scheduled future
     */
    private void scheduleThread() {
        scheduleThread(r.nextInt(6000));
    }

    /**
     * Schedules the changeBitRunnable with the specified delay, cancelling the previous scheduled
     * future
     *
     * @param delay the delay in milliseconds
     */
    private void scheduleThread(int delay) {
        if (future != null) future.cancel(false);
        future =
                scheduler.scheduleAtFixedRate(
                        this::tick, delay, Style.changeBitSpeed, TimeUnit.MILLISECONDS);
    }

    /** Shifts the bits back by one and adds a new bit to the end */
    private synchronized void changeBit() {
        if (isRandom) {
            bits.removeFirst();
            bits.addLast(getRandomBit(r));
        }
    }

    /**
     * Gets a new random bit
     *
     * @param r the {@link Random} object to use
     * @return A new random bit as a {@link String}
     */
    private String getRandomBit(Random r) {
        String[] available = symbols;
        return available[r.nextInt(available.length)];
    }

    /**
     * Gets the width the BitSequence would be on the screen
     *
     * @return the width of the BitSequence
     */
    public static float getWidth() {
        Paint paint = new Paint();
        paint.setTextSize(Style.defaultTextSize);
        return paint.measureText("0");
    }

    /**
     * Draws this BitSequence on the screen
     *
     * @param canvas the {@link Canvas} on which to draw the BitSequence
     */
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
