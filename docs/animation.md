# Wallpaper animation checks

Compare 1.9.0 (build 17) with 1.8.4 (commit `cf1cc9c`) at the same settings.
Start with smooth movement and highlights off. Binary and Matrix should keep
their original spacing. In both custom modes, try `android` at sizes 39, 40 and
41. Increasing the size should never pack more columns into the same width.

For an upgrade from the internal 1.9.0 build (16), turn on **Highlight First
Character** before updating. Check that **Highlight Leading Characters** stays
on and defaults to five. Set the count to one to highlight just the tip.

## Timing and lifecycle

- Each engine owns one `WallpaperAnimation`. Android delivers its frame callbacks
  on the main thread. Settings windows publish immutable snapshots on pause and
  stop. The preview and live wallpaper build separate columns and paint state.
- Movement uses elapsed frame time at up to 60 draws per second. With depth off,
  pixels per second equal text size × falling speed percentage / 10. Depth uses
  the original 0.8–1.0 scale, with speed multiplied by its fourth power.
- Random columns independently accumulate fractional character changes at
  change speed percentage / 10 symbols per second. Smooth movement is the default.
  With **Stepped Movement**, a column jumps at each symbol change. Each jump
  covers one full interval of travel, including fractional pixels. Exact text
  keeps the same characters and uses **Step Speed** for the jump frequency.
  The speed slider is disabled for smooth exact text and retains its value.
- Hidden engines cancel callbacks. An explicit system redraw request can still
  paint a single buffer before visibility. On resume the first frame restores the
  previous position. A display stall over 250 ms advances one nominal frame
  instead of replaying missed changes. Intentional stagger delays remain intact.
- Color, highlight and fade edits preserve positions, characters and timing.
  Each engine reuses the split graphemes and measured column spacing for these
  edits, then refreshes the paints and recorded text. A surface resize or change
  to motion, text or geometry rebuilds the columns. Surface destruction releases
  them and engine destruction also removes the settings listener.
- Frames with no pixel or character changes need no canvas. If every column
  is waiting, the next callback waits for the earliest entrance or step. Long exact
  trails share text and opacity values. At 64 or more graphemes and text size
  24 or smaller, each engine records 32-glyph sections as they enter view.
  Columns with the same size and blur reuse those sections. The cache is
  released with the columns when settings or surface dimensions change.

## Appearance to preserve

- Binary draws 0 and 1. Matrix draws half-width katakana. Custom random mode samples
  whole graphemes from the configured text. Each change removes the top symbol and
  adds the next one at the bottom.
- Exact mode uses every grapheme once per column. For `A👩‍👩‍👧‍👧é`, the A leads at the
  bottom and the accented e trails at the top. The first character stays at the front.
- **Fade Speed** adjusts opacity along the trail. For a column of length N,
  glyph i counting from 1 at the top has alpha `round(240 × (i / N)^exponent)`,
  where `exponent = 2^((speed - 100) / 37.5)`. The minimum alpha is 12 for exact
  text and 1 for other modes. At 100% the fade is linear above this floor.
  At 75%, 100% and 125%, the fifth glyph in a ten-character column has alpha
  155, 120 and 80 respectively. The leading glyph always reaches 240.
  Movement and character timing are independent of fade.
- **Highlight Leading Characters** is off by default. **Characters to Highlight**
  selects the first 1–5 graphemes (default 5), up to the length of the column.
  Only the first is bold. When white has less than 3:1 contrast against the
  background, the tip and glow turn black. Otherwise
  the tip and glow stay white. The first three use glows at 95%, 45% and 15%
  opacity with a radius of 8% of text size. Each successive glyph mixes in 20%
  more of the original foreground
  color. The fourth and fifth have no glow. Highlighting preserves the
  normal fade, size and spacing. Clipping never promotes another character.
- With depth off, baseline spacing equals the configured text size in pixels.
  Binary and Matrix keep their horizontal spacing of two thirds of the width
  of a zero. Both custom modes use that as a minimum and leave room for the
  widest complete grapheme, rounding its measured advance up to a whole pixel.
  Depth makes more distant columns smaller, slower and blurrier. Keep the staggered
  entrances and let the entire tail leave the surface before the column restarts.
- At size 36, falling speed 100% and depth off, expect about 360 pixels of travel
  per second. Changing character speed from 50% to 200% should change the symbol
  rate from about 5 to 20 changes per second while travel stays constant.
  With stepping enabled, expect 72 pixels per jump at 50%, 36 at 100% and 18
  at 200%. Check that characters and positions change together.

## Device acceptance checks

1. Compare recordings at the same resolution, refresh rate and settings. Check
   direction, spacing, opacity and travel over time. Random symbols and start
   delays will vary. Include the smallest text size, maximum speed and long exact text.
2. Run the live wallpaper and a smaller preview together. Resize and dismiss the
   preview. The live columns should keep their characters, positions and style
   unless the user applies a settings change.
3. Hide the wallpaper behind an opaque activity, turn the screen off and resume.
   Verify no animation while hidden, no burst of catch-up work, and no duplicate
   updates after repeated surface creation and destruction.
4. In Matrix and exact text, compare Fade Speed at 25%, 75%, 100%, 125%
   and 150%. At 25% the tail should stay brighter. At 150% it should dim faster.
   Toggle Highlight Leading Characters with depth on and off. Try counts 1, 3
   and 5 on a single glyph and a long column. Switch highlighting off and back
   on to check the count is retained. Reset to Defaults should restore the
   linear fade, turn highlighting off and reset the count to 5.
5. Run the README build, Robolectric suite, lint and connected tests. Keep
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

### Sample the Beta on a phone

Install the Beta from the README and put Android platform-tools on your PATH.
Connect a phone with wireless debugging, unplug it and open the Beta preview.
After the columns fill the screen, keep the preview visible for the entire sample.

```sh
python3 tools/profile_wallpaper.py --seconds 120
```

The script reads CPU time and final proportional set size (PSS) for the
debug-signed Beta process. CPU usage can exceed 100% across multiple cores.
For a hidden sample, apply the Beta wallpaper and cover it with an opaque app.
If multiple devices are connected, set `ANDROID_SERIAL` to select one.

The optional charge reading covers the entire phone, including the display
and wireless debugging. Compare longer runs with fixed brightness and a
static wallpaper control. A zero reading can reflect the battery gauge's
resolution. The script leaves system settings and battery statistics intact.
