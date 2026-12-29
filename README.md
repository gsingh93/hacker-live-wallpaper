# Hacker Live Wallpaper

Falling columns of binary digits, katakana or custom text for Android 7.0 and newer. [Google Play](https://play.google.com/store/apps/details?id=com.gulshansingh.hackerlivewallpaper)

## Movement

Columns fall smoothly by default. Turn on **Stepped Movement** to make each
column jump when its characters change. **Falling Speed** controls overall
travel. Raising **Bit Change Speed** or **Character Change Speed** makes the
jumps smaller and more frequent. For exact text, **Step Speed** sets the
frequency without changing the text.

## Trail appearance

**Fade Speed** ranges from 25% to 150%. A lower value keeps more of each trail
bright. The default 100% preserves the original fade.

Turn on **Highlight Leading Characters** to emphasize the front of each column.
The tip changes from white to black on light backgrounds to keep it visible.
Use **Characters to Highlight** to choose 1–5 characters (default 5). The first
three can glow. The highlight blends gradually into your chosen color. Short columns
use only the characters available. Turning highlighting off keeps your count.

Highlighting is off by default. Both effects work in all four character modes,
including exact text.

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

GitHub Actions runs settings and rendering tests on an Android 15 (API 35) emulator after the debug and Beta checks pass. They check dialog recreation, drag the color wheel, and compare rendered pixels for fading, smooth movement and stepped movement. To run them locally with a connected device or emulator (API 24 or newer), use `./gradlew :app:connectedDebugAndroidTest`.

See [Wallpaper animation checks](docs/animation.md) for timing, appearance, lifecycle checks and device profiling instructions.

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

### Gradle deprecation warning

With Gradle 9.9.4 and Android Gradle Plugin 9.5.3, the built-in Kotlin plugin calls
`Configuration.setVisible(boolean)` during configuration. Gradle's detailed warning
lists removal in Gradle 11. The project build scripts do not call this method.
Recheck the trace when upgrading the Android Gradle Plugin.

```sh
./gradlew :app:assembleDebug --warning-mode all -Dorg.gradle.deprecation.trace=true
```

## Verify the debug APK

```sh
apk=app/build/outputs/apk/debug/app-debug.apk
unzip -tq "$apk"
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose "$apk"
"$ANDROID_HOME/build-tools/36.0.0/aapt" dump badging "$apk"
```

Before uploading a new build, check that its version code is higher than every previous upload in Google Play Console, including internal testing releases.

[MIT license](LICENSE)
