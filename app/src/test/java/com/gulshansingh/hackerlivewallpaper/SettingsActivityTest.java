// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper;

import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.BACKGROUND;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.BITS;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.CHANGE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.CHARACTERS;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.DEPTH;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.FADE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.FALL;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.FOREGROUND;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.HIGHLIGHT;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.HIGHLIGHT_COUNT;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.MODE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.PICKER;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.SIZE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.STEPPED;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.read;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Dialog;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.core.content.IntentCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;
import androidx.preference.CheckBoxPreference;
import androidx.preference.PreferenceGroupAdapter;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.SeekBarPreference;

import com.gulshansingh.hackerlivewallpaper.settings.CharacterMode;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Colors;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Highlight;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Motion;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.Trail;
import com.skydoves.colorpickerview.ColorPickerView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.fakes.RoboMenuItem;
import org.robolectric.shadows.ShadowToast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {24, 33, 35, 36, 37})
public class SettingsActivityTest {

    private Context context;
    private SharedPreferences prefs;

    @Before
    public void setup() {
        context = RuntimeEnvironment.getApplication();
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit().clear().apply();
    }

    private ActivityController<SettingsActivity> controller;

    private List<WallpaperSettings> observeWallpaper() {
        List<WallpaperSettings> updates = new ArrayList<>();
        ((WallpaperApplication) context).settingsCoordinator().subscribe(updates::add);
        updates.clear(); // Ignore the initial snapshot sent to a new engine.
        return updates;
    }

    private void start() {
        controller = Robolectric.buildActivity(SettingsActivity.class).setup();
        idle();
    }

    private void idle() {
        shadowOf(Looper.getMainLooper()).idle();
    }

    private SettingsActivity.SettingsFragment screen() {
        return (SettingsActivity.SettingsFragment)
                controller
                        .get()
                        .getSupportFragmentManager()
                        .findFragmentById(R.id.fragment_container);
    }

    private Dialog dialog() {
        return ((DialogFragment) screen().getChildFragmentManager().findFragmentByTag("editor"))
                .requireDialog();
    }

    private void open(String key) {
        screen().onDisplayPreferenceDialog(screen().findPreference(key));
        idle();
    }

    private void rotate() {
        controller.recreate();
        idle();
    }

    private Button ok() {
        return dialog().findViewById(android.R.id.button1);
    }

    private void confirm() {
        ok().performClick();
        idle();
    }

    private EditText input() {
        return dialog().findViewById(R.id.preference_character_set);
    }

    private void select(CharacterMode mode) {
        dialog().<Spinner>findViewById(R.id.preference_character_set_name)
                .setSelection(mode.ordinal());
        idle();
    }

    private Dialog resetDialog(SettingsActivity activity) {
        return ((SettingsActivity.ResetDialog)
                        activity.getSupportFragmentManager()
                                .findFragmentByTag(SettingsActivity.ResetDialog.TAG))
                .requireDialog();
    }

    private void reset(SettingsActivity activity) {
        activity.onOptionsItemSelected(new RoboMenuItem(R.id.menu_reset_to_defaults));
        resetDialog(activity).findViewById(android.R.id.button1).performClick();
        idle();
    }

    @After
    public void close() {
        if (controller != null) controller.close();
    }

    @Test
    public void repairsBeforeInflation() {
        prefs.edit().putString(SIZE, "bad").putString(DEPTH, "bad").putInt(MODE, 12).apply();
        start();
        assertEquals(36, screen().<SeekBarPreference>findPreference(SIZE).getValue());
        assertTrue(screen().<CheckBoxPreference>findPreference(DEPTH).isChecked());
    }

    @Test
    public void bitCountAllows32AndPreservesThePreviousMaximum() {
        prefs.edit().putInt(BITS, 15).apply();
        start();
        SeekBarPreference count = screen().findPreference(BITS);
        assertEquals(15, count.getValue());
        assertEquals(32, count.getMax());
        count.setValue(32);
        rotate();
        assertEquals(32, read(context).trail().numBits());
        reset(controller.get());
        assertEquals(10, read(context).trail().numBits());
    }

    @Test
    public void fadeSpeedSurvivesRotationAndResetsInPlace() {
        start();
        SeekBarPreference fade = screen().findPreference(FADE);
        assertEquals(25, fade.getMin());
        assertEquals(150, fade.getMax());
        assertEquals(100, fade.getValue());
        fade.setValue(37);
        rotate();
        assertEquals(37, read(context).trail().fadeSpeed());
        fade = screen().findPreference(FADE);
        assertEquals(37, fade.getValue());
        reset(controller.get());
        assertEquals(100, fade.getValue());
    }

    @Test
    public void steppedMovementUsesTheExistingRateForExactTextAndResetsToSmooth() {
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, "ABC")
                .putInt(CHANGE, 137)
                .apply();
        start();
        CheckBoxPreference steps = screen().findPreference(STEPPED);
        assertFalse(steps.isChecked());
        assertModeLabels(CharacterMode.EXACT);
        steps.performClick();
        assertTrue(screen().findPreference(CHANGE).isEnabled());
        assertFalse(screen().findPreference(BITS).isEnabled());
        rotate();
        assertTrue(read(context).motion().stepped());
        SeekBarPreference speed = screen().findPreference(CHANGE);
        assertEquals(context.getString(R.string.step_speed), speed.getTitle());
        assertEquals(137, speed.getValue());
        assertTrue(speed.isEnabled());
        speed.setValue(75);
        prefs.edit().putBoolean(STEPPED, false).apply();
        idle();
        assertFalse(speed.isEnabled());
        assertEquals(75, read(context).motion().changeBitSpeed());
        screen().findPreference(STEPPED).performClick();
        assertTrue(speed.isEnabled());
        assertEquals(75, speed.getValue());
        reset(controller.get());
        assertFalse(read(context).motion().stepped());
        assertFalse(screen().<CheckBoxPreference>findPreference(STEPPED).isChecked());
        assertModeLabels(CharacterMode.BINARY);
    }

    private void assertSummary(String key, int resource) {
        var preference = screen().findPreference(key);
        View row =
                LayoutInflater.from(controller.get())
                        .inflate(preference.getLayoutResource(), screen().getListView(), false);
        preference.onBindViewHolder(PreferenceViewHolder.createInstanceForTests(row));
        TextView summary = row.findViewById(android.R.id.summary);
        assertEquals(key, View.VISIBLE, summary.getVisibility());
        assertEquals(key, context.getString(resource), summary.getText().toString());
    }

    @Test
    public void helpTextFollowsCharacterModeAndMovement() {
        start();
        assertSummary(BITS, R.string.bits_summary);
        assertSummary(FALL, R.string.falling_summary);
        assertSummary(CHANGE, R.string.bit_change_summary);
        assertSummary(STEPPED, R.string.stepped_summary);
        assertSummary(FADE, R.string.fade_summary);
        assertSummary(DEPTH, R.string.depth_summary);
        assertSummary(HIGHLIGHT, R.string.highlight_summary);
        assertSummary(HIGHLIGHT_COUNT, R.string.highlight_count_summary);

        CheckBoxPreference steps = screen().findPreference(STEPPED);
        steps.performClick();
        assertSummary(CHANGE, R.string.bit_step_summary);
        prefs.edit().putString(MODE, CharacterMode.MATRIX.id).apply();
        assertSummary(BITS, R.string.characters_summary);
        assertSummary(CHANGE, R.string.character_step_summary);
        steps.performClick();
        assertSummary(CHANGE, R.string.character_change_summary);
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, "ABC")
                .apply();
        assertSummary(BITS, R.string.exact_count_summary);
        assertSummary(CHANGE, R.string.step_disabled_summary);
        assertSummary(STEPPED, R.string.exact_stepped_summary);
        steps.performClick();
        assertSummary(CHANGE, R.string.step_speed_summary);
        reset(controller.get());
        assertSummary(CHANGE, R.string.bit_change_summary);
        assertSummary(STEPPED, R.string.stepped_summary);
    }

    @Test
    public void highlightIsOptInAndTracksExternalChanges() {
        start();
        CheckBoxPreference highlight = screen().findPreference(HIGHLIGHT);
        SeekBarPreference count = screen().findPreference(HIGHLIGHT_COUNT);
        assertFalse(highlight.isChecked());
        assertFalse(count.isEnabled());
        assertEquals(1, count.getMin());
        assertEquals(5, count.getMax());
        assertEquals(5, count.getValue());
        highlight.performClick();
        assertTrue(count.isEnabled());
        count.setValue(3);
        rotate();
        assertTrue(read(context).highlight().enabled());
        highlight = screen().findPreference(HIGHLIGHT);
        assertTrue(highlight.isChecked());
        count = screen().findPreference(HIGHLIGHT_COUNT);
        assertTrue(count.isEnabled());
        assertEquals(3, count.getValue());
        prefs.edit().putBoolean(HIGHLIGHT, false).apply();
        idle();
        assertFalse(highlight.isChecked());
        assertFalse(count.isEnabled());
        highlight.performClick();
        assertTrue(count.isEnabled());
        assertEquals(3, count.getValue());
        prefs.edit().putInt(HIGHLIGHT_COUNT, 1).apply();
        idle();
        assertEquals(1, count.getValue());
        reset(controller.get());
        assertEquals(5, count.getValue());
        assertFalse(count.isEnabled());
        assertFalse(highlight.isChecked());
        assertFalse(read(context).highlight().enabled());
    }

    @Test
    public void resetInPlace() {
        prefs.edit()
                .putInt(SIZE, 90)
                .putInt(FOREGROUND, 0xff123456)
                .putInt(BACKGROUND, 0xffffffff)
                .apply();
        start();
        var original = screen();
        reset(controller.get());
        assertSame(original, screen());
        assertEquals(36, screen().<SeekBarPreference>findPreference(SIZE).getValue());
        assertEquals(0xff00ff00, prefs.getInt(FOREGROUND, 0));
        assertEquals(0xff000000, prefs.getInt(BACKGROUND, 0));
    }

    private void assertModeLabels(CharacterMode mode) {
        assertEquals(mode, read(context).mode());
        boolean binary = mode == CharacterMode.BINARY;
        assertEquals(
                context.getString(binary ? R.string.number_of_bits : R.string.number_of_characters),
                screen().findPreference(BITS).getTitle());
        assertEquals(
                context.getString(
                        switch (mode) {
                            case BINARY -> R.string.bit_change_speed;
                            case EXACT -> R.string.step_speed;
                            default -> R.string.character_change_speed;
                        }),
                screen().findPreference(CHANGE).getTitle());
        assertEquals(
                context.getString(
                        binary
                                ? R.string.bit_color_dialog_title
                                : R.string.character_color_dialog_title),
                screen().findPreference(FOREGROUND).getTitle());
        assertEquals(mode != CharacterMode.EXACT, screen().findPreference(BITS).isEnabled());
        assertEquals(mode != CharacterMode.EXACT, screen().findPreference(CHANGE).isEnabled());
        assertTrue(screen().findPreference(FALL).isEnabled());
        assertTrue(screen().findPreference(FADE).isEnabled());
        assertTrue(screen().findPreference(HIGHLIGHT).isEnabled());
    }

    @Test
    public void modeLabelsFollowConfirmedSelectionAndReset() {
        start();
        assertModeLabels(CharacterMode.BINARY);
        screen().<SeekBarPreference>findPreference(CHANGE).setValue(155);
        for (CharacterMode mode :
                new CharacterMode[] {
                    CharacterMode.MATRIX, CharacterMode.RANDOM, CharacterMode.EXACT
                }) {
            open(CHARACTERS);
            select(mode);
            if (mode.custom()) input().setText("ABC");
            confirm();
            assertModeLabels(mode);
        }
        rotate();
        assertModeLabels(CharacterMode.EXACT);
        assertEquals(155, read(context).motion().changeBitSpeed());
        open(CHARACTERS);
        select(CharacterMode.BINARY);
        dialog().cancel();
        idle();
        assertModeLabels(CharacterMode.EXACT);
        open(CHARACTERS);
        select(CharacterMode.MATRIX);
        confirm();
        assertModeLabels(CharacterMode.MATRIX);
        assertEquals(155, screen().<SeekBarPreference>findPreference(CHANGE).getValue());
        reset(controller.get());
        assertModeLabels(CharacterMode.BINARY);
    }

    @Test
    public void colorDialogTitleTracksModeWithoutLosingDraft() {
        start();
        open(FOREGROUND);
        int titleId = androidx.appcompat.R.id.alertTitle;
        TextView title = dialog().findViewById(titleId);
        assertEquals(context.getString(R.string.bit_color_dialog_title), title.getText());
        adjustBrightness();
        int draft = swatch();
        prefs.edit().putString(MODE, CharacterMode.MATRIX.id).apply();
        idle();
        assertEquals(context.getString(R.string.character_color_dialog_title), title.getText());
        assertEquals(draft, swatch());
        rotate();
        title = dialog().findViewById(titleId);
        assertEquals(context.getString(R.string.character_color_dialog_title), title.getText());
        assertEquals(draft, swatch());
        confirm();
        open(BACKGROUND);
        title = dialog().findViewById(titleId);
        assertEquals(context.getString(R.string.background_color_dialog_title), title.getText());
    }

    @Test
    public void independentDraftsRotate() {
        start();
        open(CHARACTERS);
        select(CharacterMode.RANDOM);
        input().setText("abc");
        select(CharacterMode.EXACT);
        input().setText(" hello ");
        rotate();
        assertEquals(" hello ", input().getText().toString());
        select(CharacterMode.RANDOM);
        assertEquals("abc", input().getText().toString());
        select(CharacterMode.EXACT);
        confirm();
        assertEquals(" hello ", read(context).text());
        assertFalse(screen().findPreference(BITS).isEnabled());
        assertEquals(
                context.getString(R.string.exact_text),
                screen().findPreference(CHARACTERS).getSummary());
    }

    @Test
    public void cancelAndDuplicate() {
        start();
        open(CHARACTERS);
        Dialog first = dialog();
        open(CHARACTERS);
        assertSame(first, dialog());
        select(CharacterMode.EXACT);
        input().setText("discard");
        dialog().cancel();
        idle();
        assertFalse(prefs.contains(CharacterMode.EXACT.key));
        assertEquals(CharacterMode.BINARY, read(context).mode());
    }

    @Test
    public void invisibleText() {
        start();
        open(CHARACTERS);
        select(CharacterMode.RANDOM);
        for (String text :
                new String[] {
                    "", "  ", "\u2800", " \u2800\u200b", "\u200b\u200c\u200d", "\u00ad\ufe0f"
                }) {
            input().setText(text);
            assertFalse(ok().isEnabled());
        }
        input().setText("👩‍👩‍👧‍👧");
        assertTrue(ok().isEnabled());
    }

    @Test
    public void emojiPasteAtLimit() {
        start();
        open(CHARACTERS);
        select(CharacterMode.EXACT);
        input().setText("x".repeat(1023) + "Z");
        input().getText().replace(1023, 1024, "👩‍👩‍👧‍👧");
        assertEquals('Z', input().getText().charAt(1023));
        input().getText().delete(1023, 1024);
        assertEquals(1023, input().length());
    }

    @Test
    public void staleDialogSurvivesRotation() {
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, "old")
                .apply();
        start();
        open(CHARACTERS);
        prefs.edit()
                .putString(MODE, CharacterMode.MATRIX.id)
                .putString(CharacterMode.EXACT.key, "new")
                .apply();
        rotate();
        confirm();
        assertEquals(CharacterMode.MATRIX, read(context).mode());
        assertEquals("new", prefs.getString(CharacterMode.EXACT.key, null));
    }

    @Test
    public void untouchedLegacyText() {
        String legacy = "a".repeat(1200);
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, legacy)
                .apply();
        start();
        open(CHARACTERS);
        assertEquals(1024, input().length());
        confirm();
        assertEquals(legacy, prefs.getString(CharacterMode.EXACT.key, null));
    }

    @Test
    public void explicitCustomAfterOtherWindowReset() {
        prefs.edit()
                .putString(MODE, CharacterMode.RANDOM.id)
                .putString(CharacterMode.RANDOM.key, "ABC")
                .apply();
        start();
        open(CHARACTERS);
        select(CharacterMode.MATRIX);
        try (var other = Robolectric.buildActivity(SettingsActivity.class).setup()) {
            reset(other.get());
            select(CharacterMode.RANDOM);
            rotate();
            assertEquals("ABC", input().getText().toString());
            confirm();
            assertEquals(CharacterMode.RANDOM, read(context).mode());
            assertEquals("ABC", read(context).text());
        }
    }

    @Test
    public void resetAfterSwitchingBackWinsOverAnUneditedDraft() {
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, "old")
                .apply();
        start();
        open(CHARACTERS);
        select(CharacterMode.MATRIX);
        select(CharacterMode.EXACT);
        try (var other = Robolectric.buildActivity(SettingsActivity.class).setup()) {
            reset(other.get());
            rotate();
            confirm();
            assertEquals("old", prefs.getString(CharacterMode.EXACT.key, null));
            assertEquals(CharacterMode.BINARY, read(context).mode());
        }
    }

    @Test
    public void twoWindowsRestoreSlider() {
        var updates = observeWallpaper();
        try (var first = Robolectric.buildActivity(SettingsActivity.class).setup();
                var other = Robolectric.buildActivity(SettingsActivity.class).setup()) {
            var second =
                    (SettingsActivity.SettingsFragment)
                            other.get()
                                    .getSupportFragmentManager()
                                    .findFragmentById(R.id.fragment_container);
            var original =
                    (SettingsActivity.SettingsFragment)
                            first.get()
                                    .getSupportFragmentManager()
                                    .findFragmentById(R.id.fragment_container);
            second.<SeekBarPreference>findPreference(SIZE).setValue(60);
            other.pause();
            assertEquals(1, updates.size());
            assertEquals(60, updates.get(0).trail().textSize());
            assertEquals(60, original.<SeekBarPreference>findPreference(SIZE).getValue());
            original.<SeekBarPreference>findPreference(SIZE).setValue(36);
            assertEquals(36, prefs.getInt(SIZE, 0));
            first.pause();
            assertEquals(2, updates.size());
            assertEquals(36, updates.get(1).trail().textSize());
            first.resume();
            other.resume().pause();
            assertEquals(2, updates.size());
            other.resume();
        }
    }

    @Test
    public void pauseThenStop() {
        var updates = observeWallpaper();
        try (var window = Robolectric.buildActivity(SettingsActivity.class).setup()) {
            window.pause();
            assertEquals(0, updates.size());
            prefs.edit().putInt(SIZE, 45).apply();
            window.stop();
            assertEquals(1, updates.size());
            window.restart().start().resume().pause();
            assertEquals(1, updates.size());
            window.resume();
        }
    }

    @Test
    public void percentagesRebind() {
        start();
        var slider = screen().<SeekBarPreference>findPreference(FALL);
        var view =
                LayoutInflater.from(controller.get())
                        .inflate(slider.getLayoutResource(), screen().getListView(), false);
        var holder = PreferenceViewHolder.createInstanceForTests(view);
        TextView label = view.findViewById(androidx.preference.R.id.seekbar_value);
        for (int value : new int[] {100, 121, 100, 200}) {
            slider.setValue(value);
            slider.onBindViewHolder(holder);
            assertEquals(value + "%", label.getText().toString());
        }
    }

    @Test
    @Config(sdk = 35, qualifiers = "w360dp-h800dp-port")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void highlightTitleWrapsAtLargerFontSizes() {
        RuntimeEnvironment.setFontScale(1.3f);
        start();
        var list = screen().getListView();
        var adapter = (PreferenceGroupAdapter) list.getAdapter();
        int position = adapter.getPreferenceAdapterPosition(HIGHLIGHT);
        var holder = adapter.onCreateViewHolder(list, adapter.getItemViewType(position));
        adapter.onBindViewHolder(holder, position);
        View row = holder.itemView;
        int width = Math.round(360 * context.getResources().getDisplayMetrics().density);
        row.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), 0);
        row.layout(0, 0, width, row.getMeasuredHeight());
        TextView title = row.findViewById(android.R.id.title);
        assertTrue(title.getLineCount() > 1);
        for (int line = 0; line < title.getLineCount(); line++)
            assertEquals(0, title.getLayout().getEllipsisCount(line));
    }

    @Test
    @Config(sdk = 35, qualifiers = "w360dp-h800dp-port")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void customModeLabelsFitWithoutChangingSavedIdentifiers() {
        RuntimeEnvironment.setFontScale(1.3f);
        prefs.edit()
                .putString(MODE, "Custom (random characters)")
                .putString(CharacterMode.RANDOM.key, "ABC")
                .apply();
        start();
        open(CHARACTERS);
        assertEquals("ABC", input().getText().toString());
        Spinner spinner = dialog().findViewById(R.id.preference_character_set_name);
        for (CharacterMode mode : new CharacterMode[] {CharacterMode.EXACT, CharacterMode.RANDOM}) {
            select(mode);
            TextView label = (TextView) spinner.getSelectedView();
            assertEquals(context.getString(mode.label), label.getText());
            assertEquals(0, label.getLayout().getEllipsisCount(0));
        }
        confirm();
        assertEquals("Custom (random characters)", prefs.getString(MODE, null));
    }

    @Test
    public void scrollPosition() {
        start();
        var list = screen().getListView();
        list.layout(0, 0, 400, 300);
        list.scrollBy(0, 200);
        int offset = list.computeVerticalScrollOffset();
        assertTrue(offset > 0);
        controller.pause().stop().restart().start().resume();
        assertSame(list, screen().getListView());
        assertEquals(offset, list.computeVerticalScrollOffset());
    }

    @Test
    @Config(sdk = {35, 36, 37})
    public void systemBarsAndCutout() {
        start();
        View root = controller.get().findViewById(R.id.settings_root);
        var bars =
                new WindowInsetsCompat.Builder()
                        .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, 80, 0, 60))
                        .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(20, 90, 0, 0))
                        .build();
        ViewCompat.dispatchApplyWindowInsets(root, bars);
        assertEquals(90, root.getPaddingTop());
        assertEquals(20, root.getPaddingLeft());
        assertEquals(60, root.getPaddingBottom());
    }

    @Test
    public void directPicker() {
        start();
        screen().findPreference(PICKER).performClick();
        Intent intent = shadowOf(controller.get()).getNextStartedActivity();
        assertEquals(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER, intent.getAction());
        assertEquals(
                new ComponentName(context, HackerWallpaperService.class),
                IntentCompat.getParcelableExtra(
                        intent,
                        WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        ComponentName.class));
    }

    public static class Restricted extends SettingsActivity {
        @Override
        protected void onCreate(android.os.Bundle state) {
            setTheme(R.style.AppTheme);
            super.onCreate(state);
        }

        List<String> actions = new ArrayList<>();
        boolean blocked;

        @Override
        public void startActivity(Intent i) {
            actions.add(i.getAction());
            if (blocked) throw new SecurityException();
            if (actions.size() == 1) throw new ActivityNotFoundException();
        }
    }

    @Test
    public void chooserFallback() {
        try (var c = Robolectric.buildActivity(Restricted.class).setup()) {
            c.get().chooseWallpaper();
            assertEquals(
                    Arrays.asList(
                            WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER,
                            WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER),
                    c.get().actions);
        }
    }

    @Test
    public void restrictedPicker() {
        try (var c = Robolectric.buildActivity(Restricted.class).setup()) {
            c.get().blocked = true;
            c.get().chooseWallpaper();
            assertEquals(2, c.get().actions.size());
            assertEquals(
                    context.getString(R.string.picker_unavailable),
                    ShadowToast.getTextOfLatestToast());
        }
    }

    private int swatch() {
        return ((ColorDrawable) dialog().findViewById(R.id.swatch).getBackground()).getColor();
    }

    @Test
    @Config(sdk = 35)
    public void crossingWheelCenterPreservesBrightness() {
        start();
        open(FOREGROUND);
        adjustBrightness(.35f);
        View wheel = dialog().findViewById(R.id.wheel);
        float[] hsv = new float[3];
        Color.colorToHSV(swatch(), hsv);
        float brightness = hsv[2];
        assertEquals(.35f, brightness, .05f);
        int[] actions = {MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP};
        for (int i = 0; i < actions.length; i++) {
            MotionEvent event =
                    MotionEvent.obtain(
                            0,
                            1 + i,
                            actions[i],
                            wheel.getWidth() * .5f,
                            wheel.getHeight() * (.2f + .3f * i),
                            0);
            assertTrue(wheel.dispatchTouchEvent(event));
            event.recycle();
            idle();
            Color.colorToHSV(swatch(), hsv);
            assertEquals(brightness, hsv[2], .01f);
            if (i == 1) assertTrue(hsv[1] < .05f);
        }
        assertTrue(hsv[1] > .4f);
        int selected = swatch();
        confirm();
        assertEquals(selected, read(context).colors().foreground());
    }

    private void touchWheelWithoutDrainingCallbacks() {
        View wheel = dialog().findViewById(R.id.wheel);
        MotionEvent down =
                MotionEvent.obtain(
                        0,
                        1,
                        MotionEvent.ACTION_DOWN,
                        wheel.getWidth() * .5f,
                        wheel.getHeight() * .6f,
                        0);
        assertTrue(wheel.dispatchTouchEvent(down));
        down.recycle();
    }

    @Test
    @Config(sdk = 35)
    public void queuedWheelTouchCannotUpdateRecreatedDialog() {
        start();
        open(FOREGROUND);
        int original = swatch();
        touchWheelWithoutDrainingCallbacks();
        rotate();
        assertEquals(original, swatch());
        adjustBrightness();
        int selected = swatch();
        assertNotEquals(original, selected);
        confirm();
        assertEquals(selected, read(context).colors().foreground());
    }

    @Test
    @Config(sdk = 35)
    public void queuedWheelTouchCannotUpdateDismissedDialog() {
        start();
        open(FOREGROUND);
        int original = swatch();
        touchWheelWithoutDrainingCallbacks();
        ((DialogFragment) screen().getChildFragmentManager().findFragmentByTag("editor"))
                .dismissNow();
        idle();
        assertEquals(original, read(context).colors().foreground());
    }

    private void adjustBrightness() {
        adjustBrightness(0.4f);
    }

    private void adjustBrightness(float fraction) {
        View slider = dialog().findViewById(R.id.brightness);
        assertTrue(slider.getWidth() > 0);
        for (int action :
                new int[] {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP
                }) {
            MotionEvent e =
                    MotionEvent.obtain(
                            0, 1, action, slider.getWidth() * fraction, slider.getHeight() / 2f, 0);
            slider.dispatchTouchEvent(e);
            e.recycle();
        }
        idle();
    }

    @Test
    @Config(qualifiers = "w480dp-h240dp-land")
    public void compactCharacterDialogCanScrollToEditableText() {
        start();
        open(CHARACTERS);
        select(CharacterMode.EXACT);
        input().setText("first\nsecond\nthird\nfourth\nfifth");
        idle();
        ScrollView scroll = dialog().findViewById(R.id.character_scroll);
        scroll.fullScroll(View.FOCUS_DOWN);
        idle();
        assertTrue(input().getHeight() >= input().getLineHeight());
        assertTrue(input().getGlobalVisibleRect(new android.graphics.Rect()));
        assertTrue(ok().getGlobalVisibleRect(new android.graphics.Rect()));
        confirm();
        assertEquals("first\nsecond\nthird\nfourth\nfifth", read(context).text());
    }

    @Test
    @Config(qualifiers = "w480dp-h240dp-land")
    public void compactColorDialogCanSwipeFromPreviewWithoutChangingColor() {
        start();
        open(FOREGROUND);
        ScrollView scroll = dialog().findViewById(R.id.color_scroll);
        View preview = dialog().findViewById(R.id.color_hex);
        android.graphics.Rect rect = new android.graphics.Rect();
        assertTrue(preview.getLocalVisibleRect(rect));
        scroll.offsetDescendantRectToMyCoords(preview, rect);
        int initial = swatch();
        long now = android.os.SystemClock.uptimeMillis();
        for (int i = 0; i <= 5; i++) {
            int action =
                    i == 0
                            ? MotionEvent.ACTION_DOWN
                            : i == 5 ? MotionEvent.ACTION_UP : MotionEvent.ACTION_MOVE;
            MotionEvent event =
                    MotionEvent.obtain(
                            now,
                            now + i * 20,
                            action,
                            rect.centerX(),
                            rect.bottom * (1f - .18f * i) - 1,
                            0);
            scroll.dispatchTouchEvent(event);
            event.recycle();
        }
        idle();
        assertTrue(scroll.getScrollY() > 0);
        assertEquals(initial, swatch());
        scroll.scrollTo(0, scroll.getChildAt(0).getHeight());
        assertTrue(dialog().findViewById(R.id.brightness).getGlobalVisibleRect(rect));
        assertTrue(ok().getGlobalVisibleRect(rect));
        adjustBrightness();
        int draft = swatch();
        assertNotEquals(0xff00ff00, draft);
        confirm();
        assertEquals(draft, read(context).colors().foreground());
    }

    @Test
    public void blackShowsBrightnessHintWithoutMovingSlider() {
        start();
        open(BACKGROUND);
        View hint = dialog().findViewById(R.id.color_hint);
        View slider = dialog().findViewById(R.id.brightness);
        assertEquals(View.VISIBLE, hint.getVisibility());
        int[] before = new int[2];
        slider.getLocationOnScreen(before);
        adjustBrightness(.7f);
        assertEquals(View.INVISIBLE, hint.getVisibility());
        int[] after = new int[2];
        slider.getLocationOnScreen(after);
        assertEquals(before[1], after[1]);
        adjustBrightness(0);
        rotate();
        assertEquals(View.VISIBLE, dialog().findViewById(R.id.color_hint).getVisibility());
    }

    @Test
    public void hexEntryAcceptsBothFormatsAndKeepsExactRgbAcrossRotation() {
        start();
        open(BACKGROUND);
        EditText hex = dialog().findViewById(R.id.color_hex);
        hex.setText("0ab3fE");
        idle();
        assertTrue(ok().isEnabled());
        assertEquals(0xff0ab3fe, swatch());
        assertEquals(Color.BLACK, read(context).colors().background());
        rotate();
        assertEquals(0xff0ab3fe, swatch());
        confirm();
        assertEquals(0xff0ab3fe, read(context).colors().background());
        open(FOREGROUND);
        dialog().<EditText>findViewById(R.id.color_hex).setText("#112233");
        idle();
        confirm();
        assertEquals(0xff112233, read(context).colors().foreground());
    }

    @Test
    public void incompleteHexSurvivesRotationAndCancelLeavesColorUntouched() {
        start();
        open(FOREGROUND);
        EditText hex = dialog().findViewById(R.id.color_hex);
        for (String invalid : new String[] {"", "#abc", "12345z", "12345678", "#1234"}) {
            hex.setText(invalid);
            assertFalse(ok().isEnabled());
            assertEquals(Color.GREEN, swatch());
        }
        rotate();
        assertFalse(ok().isEnabled());
        hex = dialog().findViewById(R.id.color_hex);
        assertEquals("#1234", hex.getText().toString());
        hex.append("56");
        assertTrue(ok().isEnabled());
        assertEquals(0xff123456, swatch());
        dialog().cancel();
        idle();
        assertEquals(Color.GREEN, read(context).colors().foreground());
    }

    @Test
    public void brightnessUsesEnteredHueAndReplacesIncompleteHex() {
        start();
        open(FOREGROUND);
        EditText hex = dialog().findViewById(R.id.color_hex);
        hex.setText("#0000FF");
        idle();
        hex.setText("00");
        assertFalse(ok().isEnabled());
        adjustBrightness(.5f);
        assertTrue(ok().isEnabled());
        assertTrue(Color.blue(swatch()) > 100 && Color.blue(swatch()) < 155);
        assertEquals(0, Color.green(swatch()));
        assertEquals(0, Color.red(swatch()));
        assertEquals(String.format("#%06X", swatch() & 0xffffff), hex.getText().toString());
        confirm();
    }

    @Test
    public void selectedColorIsReadableInDialogAndSettings() {
        start();
        assertEquals("#000000", screen().findPreference(BACKGROUND).getSummary());
        open(FOREGROUND);
        TextView hex = dialog().findViewById(R.id.color_hex);
        assertEquals("#00FF00", hex.getText().toString());
        prefs.edit().putInt(FOREGROUND, 0xff0abcde).apply();
        idle();
        assertEquals("#0ABCDE", hex.getText().toString());
        assertEquals(
                context.getString(R.string.selected_color, "#0ABCDE"),
                dialog().findViewById(R.id.swatch).getContentDescription());
        adjustBrightness();
        String draft = hex.getText().toString();
        assertNotEquals("#0ABCDE", draft);
        assertEquals("#0ABCDE", screen().findPreference(FOREGROUND).getSummary());
        rotate();
        hex = dialog().findViewById(R.id.color_hex);
        assertEquals(draft, hex.getText().toString());
        assertEquals(
                context.getString(R.string.selected_color, draft),
                dialog().findViewById(R.id.swatch).getContentDescription());
        confirm();
        assertEquals(draft, screen().findPreference(FOREGROUND).getSummary());
    }

    @Test
    public void untouchedColorTracksOtherWindowAndReset() {
        start();
        open(FOREGROUND);
        prefs.edit().putInt(FOREGROUND, 0xff0000ff).apply();
        idle();
        assertEquals(0xff0000ff, swatch());
        try (var other = Robolectric.buildActivity(SettingsActivity.class).setup()) {
            reset(other.get());
            assertEquals(0xff00ff00, swatch());
        }
        adjustBrightness();
        assertTrue((swatch() & 0xff00) > 0);
        assertEquals(0, swatch() & 0xff00ff);
        confirm();
        assertNotEquals(0xff00ff00, read(context).colors().foreground());
    }

    @Test
    public void untouchedColorCatchesUpAfterStop() {
        start();
        open(BACKGROUND);
        controller.pause().stop();
        prefs.edit().putInt(BACKGROUND, 0xff123456).apply();
        controller.restart().start().resume().visible();
        idle();
        assertEquals(0xff123456, swatch());
        rotate();
        assertEquals(0xff123456, swatch());
        confirm();
        assertEquals(0xff123456, read(context).colors().background());
    }

    @Test
    public void editedColorSurvivesOtherWindowAndRotationUntilCancelled() {
        start();
        open(FOREGROUND);
        adjustBrightness();
        int local = swatch();
        prefs.edit().putInt(FOREGROUND, 0xff112233).apply();
        idle();
        assertEquals(local, swatch());
        rotate();
        assertEquals(local, swatch());
        dialog().cancel();
        idle();
        assertEquals(0xff112233, read(context).colors().foreground());
    }

    @Test
    public void restoredForeground() {
        prefs.edit().putInt(FOREGROUND, 0xff123456).apply();
        start();
        open(FOREGROUND);
        rotate();
        assertEquals(0xff123456, swatch());
        dialog().<ColorPickerView>findViewById(R.id.wheel).fireColorListener(0xff123455, false);
        confirm();
        assertEquals(0xff123456, read(context).colors().foreground());
    }

    @Test
    public void brightnessRotatesAndSavesOnlyOnConfirm() {
        start();
        open(FOREGROUND);
        adjustBrightness();
        int draft = swatch();
        assertNotEquals(0xff00ff00, draft);
        assertEquals(0xff00ff00, read(context).colors().foreground());
        rotate();
        assertEquals(draft, swatch());
        prefs.edit().putInt(BACKGROUND, 0xff123456).apply();
        confirm();
        assertEquals(draft, read(context).colors().foreground());
        assertEquals(0xff123456, read(context).colors().background());
    }

    @Test
    public void cancelColor() {
        start();
        open(FOREGROUND);
        adjustBrightness();
        dialog().cancel();
        idle();
        assertEquals(0xff00ff00, read(context).colors().foreground());
    }

    @Test
    @Config(sdk = {24, 26, 33, 35, 36, 37})
    public void launcherAndThumbnail() {
        var icon = context.getDrawable(R.mipmap.ic_launcher);
        assertNotNull(icon);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            var adaptive = (android.graphics.drawable.AdaptiveIconDrawable) icon;
            assertNotNull(adaptive.getBackground());
            assertNotNull(adaptive.getForeground());
            if (android.os.Build.VERSION.SDK_INT >= 33) assertNotNull(adaptive.getMonochrome());
        }
        assertTrue(
                context.getDrawable(R.drawable.wallpaper_thumbnail)
                        instanceof android.graphics.drawable.VectorDrawable);
    }

    @Test
    public void upgradeFrom182PreservesSettings() {
        // Deliberately use the literal keys and types shipped in 1.8.2.
        prefs.edit()
                .putString("character_set_name", "Custom (exact text)")
                .putString("custom_character_string", " old text ")
                .putString("custom_character_set", "XYZ")
                .putInt("num_bits", 14)
                .putInt("text_size", 48)
                .putInt("falling_speed", 75)
                .putInt("change_bit_speed", 120)
                .putInt("bit_color", 0xff123456)
                .putInt("background_color", 0xff654321)
                .putBoolean("enable_depth", false)
                .apply();
        var before = prefs.getAll();
        start();
        assertEquals(
                new WallpaperSettings(
                        CharacterMode.EXACT,
                        " old text ",
                        new Trail(14, 48, 100, false),
                        new Motion(75, 120, false),
                        new Colors(0xff123456, 0xff654321),
                        new Highlight(false, 5, 5)),
                read(context));
        assertFalse(screen().findPreference(BITS).isEnabled());
        assertFalse(screen().findPreference(CHANGE).isEnabled());
        open(CHARACTERS);
        select(CharacterMode.RANDOM);
        assertEquals("XYZ", input().getText().toString());
        dialog().cancel();
        idle();
        var upgraded = new java.util.HashMap<String, Object>(before);
        upgraded.put(STEPPED, false);
        upgraded.put(FADE, 100);
        upgraded.put(HIGHLIGHT, false);
        upgraded.put(HIGHLIGHT_COUNT, 5);
        assertEquals(upgraded, prefs.getAll());
    }

    @Test
    public void zeroBrightnessPreservesHueOnRotation() {
        start();
        open(FOREGROUND);
        adjustBrightness(0);
        assertEquals(0xff000000, swatch());
        rotate();
        assertEquals(0xff000000, swatch());
        adjustBrightness(.75f);
        int restored = swatch();
        assertTrue((restored & 0xff00) > 0);
        assertEquals(0, restored & 0xff00ff);
        confirm();
        assertEquals(restored, read(context).colors().foreground());
    }

    @Test
    public void newCustomTextIsVisibleBeforeConfirm() {
        prefs.edit().putString(CharacterMode.EXACT.key, "first").apply();
        start();
        open(CHARACTERS);
        prefs.edit().putString(CharacterMode.EXACT.key, "second").apply();
        select(CharacterMode.EXACT);
        assertEquals("second", input().getText().toString());
        prefs.edit().putString(CharacterMode.EXACT.key, "third").apply();
        assertEquals("third", input().getText().toString());
        confirm();
        assertEquals("third", read(context).text());
    }

    @Test
    public void editedDraftSurvivesOtherWindowChanges() {
        start();
        open(CHARACTERS);
        select(CharacterMode.EXACT);
        input().setText("local");
        prefs.edit().putString(CharacterMode.EXACT.key, "remote").apply();
        rotate();
        assertEquals("local", input().getText().toString());
        dialog().cancel();
        idle();
        assertEquals("remote", prefs.getString(CharacterMode.EXACT.key, null));
    }

    @Test
    public void draftSelectionSurvivesSwitchAndRotation() {
        start();
        open(CHARACTERS);
        select(CharacterMode.EXACT);
        input().setText("before and after");
        input().setSelection(7, 10);
        select(CharacterMode.RANDOM);
        input().setText("xyz");
        input().setSelection(2);
        rotate();
        assertEquals(2, input().getSelectionStart());
        select(CharacterMode.EXACT);
        assertEquals(7, input().getSelectionStart());
        assertEquals(10, input().getSelectionEnd());
        rotate();
        assertEquals(7, input().getSelectionStart());
        assertEquals(10, input().getSelectionEnd());
    }

    private Dialog licenseDialog(String tag) {
        return ((LicensesDialog)
                        controller.get().getSupportFragmentManager().findFragmentByTag(tag))
                .requireDialog();
    }

    @Test
    public void licensesShowOfflineTermsAndNoticesAcrossRotation() {
        start();
        var before = prefs.getAll();
        var menuItem = new RoboMenuItem(R.id.menu_licenses);
        controller.get().onOptionsItemSelected(menuItem);
        controller.get().onOptionsItemSelected(menuItem);
        rotate();
        Dialog appLicense = licenseDialog(LicensesDialog.TAG);
        String terms = appLicense.<TextView>findViewById(android.R.id.message).getText().toString();
        assertTrue(terms.contains("Violet Sorelle"));
        assertTrue(terms.contains("GNU GENERAL PUBLIC LICENSE"));
        assertTrue(terms.contains("Version 3, 29 June 2007"));
        appLicense.findViewById(android.R.id.button2).performClick();
        idle();
        rotate();
        Dialog libraries = licenseDialog(LicensesDialog.LIBRARIES);
        String notices =
                libraries.<TextView>findViewById(android.R.id.message).getText().toString();
        assertTrue(notices.contains("androidx.appcompat:appcompat:"));
        assertTrue(notices.contains("com.github.skydoves:colorpickerview:"));
        assertTrue(notices.contains("Version 2.0, January 2004"));
        libraries.findViewById(android.R.id.button1).performClick();
        idle();
        assertEquals(before, prefs.getAll());
    }

    @Test
    public void licensesOpenProjectSourceOnRequest() {
        start();
        controller.get().onOptionsItemSelected(new RoboMenuItem(R.id.menu_licenses));
        licenseDialog(LicensesDialog.TAG).findViewById(android.R.id.button3).performClick();
        idle();
        Intent intent = shadowOf(controller.get()).getNextStartedActivity();
        assertEquals(Intent.ACTION_VIEW, intent.getAction());
        assertTrue(
                intent.getDataString()
                        .matches(
                                "https://github[.]com/gsingh93/hacker-live-wallpaper(/tree/[0-9a-f]{40})?"));
    }

    @Test
    public void cancellingResetAfterRotationPreservesSettings() {
        prefs.edit().putInt(SIZE, 64).putString(MODE, CharacterMode.MATRIX.id).apply();
        start();
        var before = prefs.getAll();
        controller.get().onOptionsItemSelected(new RoboMenuItem(R.id.menu_reset_to_defaults));
        rotate();
        resetDialog(controller.get()).findViewById(android.R.id.button2).performClick();
        idle();
        assertEquals(before, prefs.getAll());
    }

    @Test
    public void resetSwitchesToBinaryAndKeepsBothCustomTexts() {
        prefs.edit()
                .putString("unrelated", "keep")
                .putString(CharacterMode.EXACT.key, " Hello 👋 ")
                .putString(CharacterMode.RANDOM.key, "xyz")
                .putString(MODE, CharacterMode.EXACT.id)
                .apply();
        start();
        reset(controller.get());
        assertEquals("keep", prefs.getString("unrelated", null));
        assertEquals(CharacterMode.BINARY, read(context).mode());
        open(CHARACTERS);
        select(CharacterMode.RANDOM);
        assertEquals("xyz", input().getText().toString());
        select(CharacterMode.EXACT);
        assertEquals(" Hello 👋 ", input().getText().toString());
        confirm();
        assertEquals(" Hello 👋 ", read(context).text());
    }

    @Test
    public void overlongBlankPrefixDoesNotHideLegacyCharacters() {
        String visible = "👩‍👩‍👧‍👧hello  ";
        String legacy = " ".repeat(1024) + visible;
        prefs.edit()
                .putString(MODE, CharacterMode.EXACT.id)
                .putString(CharacterMode.EXACT.key, legacy)
                .apply();
        start();
        open(CHARACTERS);
        assertEquals(visible, input().getText().toString());
        confirm();
        assertEquals(CharacterMode.EXACT, read(context).mode());
        assertEquals(visible, read(context).text());
        assertEquals(legacy, prefs.getString(CharacterMode.EXACT.key, null));
    }

    @Test
    public void preferenceXmlUsesStableKeys() {
        start();
        for (String key :
                new String[] {
                    PICKER,
                    BITS,
                    SIZE,
                    FALL,
                    CHANGE,
                    STEPPED,
                    FADE,
                    CHARACTERS,
                    FOREGROUND,
                    BACKGROUND,
                    DEPTH,
                    HIGHLIGHT,
                    HIGHLIGHT_COUNT
                }) {
            assertNotNull(key, screen().findPreference(key));
        }
    }
}
