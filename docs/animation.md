# Wallpaper animation checks

Compare 1.9.0 with 1.8.4 (commit `8ab555e`) at the same settings. The
column style is preserved while movement now continues between symbol changes.

## Timing and lifecycle

- Each engine owns one `WallpaperAnimation`. Android delivers its frame callbacks
  on the main thread. Settings windows publish immutable snapshots on pause and
  stop. The preview and live wallpaper build separate columns and paint state.
- Movement uses elapsed frame time at up to 60 draws per second. With depth off,
  pixels per second equal text size × falling speed percentage / 10. Depth uses
  the original 0.8–1.0 scale, with speed multiplied by its fourth power.
- Random columns independently accumulate fractional character changes at
  change speed percentage / 10 symbols per second. Exact text disables both
  the count and change speed controls and preserves their saved values.
- Hidden engines cancel callbacks. On resume the first frame restores the
  previous position. A display stall over 250 ms advances one nominal frame
  instead of replaying missed changes. Intentional stagger delays remain intact.
- A surface resize or settings change rebuilds the columns. Surface destruction
  releases them and engine destruction also removes the settings listener.
- Frames with no pixel or character changes need no canvas. If every column
  is waiting, the next callback waits for the earliest entrance. Long exact
  trails share text and opacity values and draw only the visible range plus
  a margin for glyphs and blur.

## Appearance to preserve

- Binary draws 0 and 1. Matrix draws half-width katakana. Custom random mode samples
  whole graphemes from the configured text. Each change removes the top symbol and
  adds the next one at the bottom.
- Exact mode uses every grapheme once per column. For `A👩‍👩‍👧‍👧é`, the A leads at the
  bottom and the accented e trails at the top. The first character stays at the front.
- A column fades toward its tail. For a column of length N, glyph i counting from
  1 at the top has alpha `round(240 × i / N)`. The bottom glyph reaches 240 even
  with 1,024 characters. Keep the selected RGB colors and opaque background.
- With depth off, baseline spacing equals the configured text size in pixels.
  Horizontal spacing is about two thirds of the measured width of the digit zero.
  Depth makes more distant columns smaller, slower and blurrier. Keep the staggered
  entrances and let the entire tail leave the surface before the column restarts.
- At size 36, falling speed 100% and depth off, expect about 360 pixels of travel
  per second. Changing character speed from 50% to 200% should change the symbol
  rate from about 5 to 20 changes per second while travel stays constant.

## Device acceptance checks

1. Compare recordings at the same resolution, refresh rate and settings. Check
   direction, spacing, opacity and travel over time. Random symbols and start
   delays will vary. Include the smallest text size, maximum speed and long exact text.
2. Run the live wallpaper and a smaller preview together. Resize and dismiss the
   preview. The live columns should keep their characters, positions and style
   unless the user applies a settings change.
3. Hide the wallpaper behind an opaque activity, turn the screen off and resume.
   Verify no drawing while hidden, no burst of catch-up work, and no duplicate
   updates after repeated surface creation and destruction.
4. Run the README build, Robolectric suite, lint and connected tests. Keep
   Android 7 support and confirm the wallpaper still appears in the system picker.

## Collecting comparable measurements

Use the same device, OS, launcher, build variant and power mode for both revisions.
Record the commit, surface dimensions and settings. Allow columns to enter before
sampling. Capture equal-duration traces for defaults, a 1,024-character exact
column, an open preview and a hidden wallpaper. Repeat each run and compare medians.

Use Android Studio System Trace or Perfetto to inspect CPU time, thread wakeups
and wallpaper surface frames. Record process memory with
`adb shell dumpsys meminfo com.gulshansingh.hackerlivewallpaper`. If counting
scheduled tasks, inspect live tasks separately from thread counts. The 1.8.4
columns share an executor thread and each has a periodic task. Check for less idle work and stable memory after
repeated preview sessions. Device measurements have yet to be collected.
