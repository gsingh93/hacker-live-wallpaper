# Hacker Live Wallpaper

Falling columns of binary digits, katakana or custom text for Android 7.0 and newer. [Google Play](https://play.google.com/store/apps/details?id=com.gulshansingh.hackerlivewallpaper)

## Character sets

Open **Character Set** to choose what falls down the screen.

- **Binary** shows zeros and ones.
- **Matrix** shows half-width katakana.
- **Custom (random)** picks characters from the text you enter.
- **Custom (exact text)** repeats your text in each column. The first character
  leads at the bottom. The text determines the column length, so the count
  slider is disabled.

The two custom modes remember separate texts. Both leave room for the widest
character, including emoji. Binary and Matrix keep their original column spacing.

## Movement

Columns fall smoothly by default. Turn on **Stepped Movement** to make each
column jump when its characters change. **Falling Speed** controls how fast
columns travel in either mode.

**Bit Change Speed** or **Character Change Speed** controls how often new
characters appear. In stepped mode, raising this setting makes the jumps smaller
and more frequent. For exact text, **Step Speed** controls how often the column
jumps and is available only when **Stepped Movement** is on.

## Trail appearance

**Fade Speed** ranges from 25% to 150%. A lower value keeps more of each trail
bright. The default 100% preserves the original fade.

Turn on **Highlight Leading Characters** to emphasize the front of each column.
The tip changes from white to black on light backgrounds to keep it visible.
Use **Characters to Highlight** to choose 1–5 characters (default 5). The first
three can glow. The highlight blends gradually into your chosen color. Short columns
use only the characters available. Turning highlighting off keeps your count.

Highlighting is off by default. Set **Characters to Highlight** to **1** to
highlight just the tip.

Changes to colors, highlights and fade take effect without restarting the
falling columns.

## Colors

Choose a color with the wheel and brightness slider, or type a six-digit RGB
hex value such as `#00FF00` or `00FF00`. If the preview is black, raise
brightness to see the selected hue. Tap **OK** to save or **Cancel** to discard.

## Resetting settings

Choose **Reset to Defaults** from the three-dot menu and confirm with **Reset**.
This switches the character set to Binary and restores the other defaults.
Both saved custom texts are available when you select their modes again.

## Build and test

Use JDK 21 with Android SDK Platform 37.0 and Build Tools 36.0.0. Set `JAVA_HOME` and `ANDROID_HOME` to your local installations. The wrapper pins Gradle 9.9.4. Java sources target Java 17.

```sh
sdkmanager "platform-tools" "platforms;android-37.0" "build-tools;36.0.0"
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug :app:assembleBeta :app:lintBeta --continue
```

Robolectric downloads Android runtimes for APIs 24, 26, 33, 35, 36 and 37 on the first run. No emulator is required. Open `app/build/reports/tests/testDebugUnitTest/index.html` and `app/build/reports/lint-results-debug.html` for details.

GitHub Actions runs settings and rendering tests on an Android 15 (API 35) emulator after the debug, Beta and unsigned release checks pass. They check dialog recreation, drag the color wheel, and compare rendered pixels for fading, smooth movement and stepped movement. To run them locally with a connected device or emulator (API 24 or newer), use `./gradlew :app:connectedDebugAndroidTest`.

### Test alongside the Play Store app

Build and install a debug-signed copy with its own application ID
(`com.gulshansingh.hackerlivewallpaper.beta`) and independent settings.

```sh
./gradlew :app:assembleBeta
adb install -r app/build/outputs/apk/beta/app-beta.apk
```

Look for **Beta · Hacker Live Wallpaper** in the launcher and live wallpaper
picker. You can preview either version without applying it. Uninstalling Beta
leaves the regular app and its settings in place.

## Verify the debug APK

```sh
apk=app/build/outputs/apk/debug/app-debug.apk
unzip -tq "$apk"
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose "$apk"
"$ANDROID_HOME/build-tools/36.0.0/aapt" dump badging "$apk"
```

## Build an unsigned Play bundle

Check that the version code in `app/build.gradle.kts` is higher than every
previous upload in Play Console, including internal tests.

```sh
./gradlew --no-daemon :app:verifyReleaseNotices :app:lintRelease :app:bundleRelease
```

Gradle writes the unsigned bundle to `app/build/outputs/bundle/release/app-release.aab`.
Release builds use R8 to optimize and obfuscate code and remove unused code
and resources. The bundle includes the mapping file that Google Play uses to
restore readable crash traces. For local debugging, archive the matching
`app/build/outputs/mapping/release/mapping.txt` with each release.

Sign the bundle locally with your registered upload key and upload it to
internal testing first. Verify the wallpaper preview, settings dialogs and
an in-place update before promoting the same build to production. Google Play
signs the APKs delivered to devices.

## License

Copyright © 2013 Violet Sorelle

You may redistribute and modify Hacker Live Wallpaper under the
[GNU General Public License, version 3 only](LICENSE) (`GPL-3.0-only`).
The app comes without warranty. Earlier versions distributed under the MIT
license remain available under those terms. The Gradle wrapper and third-party
libraries retain their own licenses.

In Settings, open **⋮ → Open source licenses** to read the GPL or choose
**Libraries** for the [third-party notices](app/src/main/assets/licenses/libraries.txt)
and Apache license. **Source code** opens the build's Git revision on GitHub
or the project page for builds from a source archive. When dependencies
change, review their licenses and update the notices. The
`verifyReleaseNotices` task checks the list against the release classpath.

Build releases from a clean, public commit. For each binary release, publish
the corresponding source at no charge.
Include the exact app revision, build scripts, and sources for the bundled
libraries, with their license and attribution notices. Link to the matching
source archive from the Play listing and any other download page. Keep the
archive available for as long as the binaries are offered.
