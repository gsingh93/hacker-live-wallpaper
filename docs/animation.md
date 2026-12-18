# Wallpaper animation checks

Use these checks to compare a future engine change with the current wallpaper. The
reference implementation is on `update2` at `1c7d1cc`. Its debug build uses the same
drawing code as the commits that added these notes.

## Appearance to preserve

- Binary draws 0 and 1. Matrix draws half-width katakana. Custom random mode samples
  whole graphemes from the configured text. Each change removes the top symbol and
  adds the next one at the bottom.
- Exact mode uses every grapheme once per column. For `A👩‍👩‍👧‍👧é`, the A leads at the
  bottom and the accented e trails at the top. The Number of Bits slider has no effect.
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

## Acceptance checks for a future refactor

1. Compare recordings at the same resolution, refresh rate and settings. Check
   direction, spacing, opacity and travel over time. Random symbols and start
   delays will vary. Include the smallest text size, maximum speed and long exact text.
2. Run the live wallpaper and a smaller preview together. Resize and dismiss the
   preview. The live columns should keep their characters, positions and style
   unless the user applies a settings change.
3. Hide the wallpaper behind an opaque activity, turn the screen off and resume.
   Verify no drawing while hidden, no burst of catch-up work, and no duplicate
   updates after repeated surface creation and destruction.
4. Run the README build, Robolectric suite, lint and connected smoke test. Keep
   Android 7 support and confirm the wallpaper still appears in the system picker.

## Collecting comparable measurements

Use the same device, OS, launcher, build variant and power mode for both revisions.
Record the commit, surface dimensions and settings. Allow columns to enter before
sampling. Capture equal-duration traces for defaults, a 1,024-character exact
column, an open preview and a hidden wallpaper. Repeat each run and compare medians.

Use Android Studio System Trace or Perfetto to inspect CPU time, thread wakeups
and wallpaper surface frames. Record process memory with
`adb shell dumpsys meminfo com.gulshansingh.hackerlivewallpaper`. If counting
scheduled tasks, inspect live tasks separately from thread counts. The current
columns share an executor thread. Check for less idle work and stable memory after
repeated preview sessions. Device measurements have yet to be collected.
