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
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.PICKER;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.SIZE;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.STEPPED;
import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.read;

import android.app.Dialog;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;
import androidx.preference.CheckBoxPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.preference.SeekBarPreference;

import com.gulshansingh.hackerlivewallpaper.settings.CharacterMode;
import com.gulshansingh.hackerlivewallpaper.settings.CharacterSetPreference;
import com.gulshansingh.hackerlivewallpaper.settings.CharacterSetPreferenceDialogFragment;
import com.gulshansingh.hackerlivewallpaper.settings.ColorDialogFragment;
import com.gulshansingh.hackerlivewallpaper.settings.ColorPreference;
import com.gulshansingh.hackerlivewallpaper.settings.SettingsCoordinator;
import com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings;

public class SettingsActivity extends AppCompatActivity {
    private SettingsCoordinator coordinator;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_settings);
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.settings_root),
                (v, window) -> {
                    Insets bars =
                            window.getInsets(
                                    WindowInsetsCompat.Type.systemBars()
                                            | WindowInsetsCompat.Type.displayCutout());
                    v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    return window;
                });
        setSupportActionBar(findViewById(R.id.toolbar));
        coordinator = ((WallpaperApplication) getApplication()).settingsCoordinator();
        if (state == null)
            getSupportFragmentManager()
                    .beginTransaction()
                    .add(R.id.fragment_container, new SettingsFragment())
                    .commit();
    }

    private void applyChanges() {
        coordinator.applyIfChanged(read(this));
    }

    @Override
    protected void onPause() {
        super.onPause();
        applyChanges();
    }

    @Override
    protected void onStop() {
        super.onStop();
        applyChanges();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.activity_settings, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        DialogFragment dialog;
        String tag;
        if (item.getItemId() == R.id.menu_reset_to_defaults) {
            dialog = new ResetDialog();
            tag = ResetDialog.TAG;
        } else if (item.getItemId() == R.id.menu_licenses) {
            dialog = new LicensesDialog();
            tag = LicensesDialog.TAG;
        } else {
            return super.onOptionsItemSelected(item);
        }
        var manager = getSupportFragmentManager();
        if (!manager.isStateSaved() && manager.findFragmentByTag(tag) == null)
            dialog.showNow(manager, tag);
        return true;
    }

    public static class ResetDialog extends DialogFragment {
        static final String TAG = "reset";

        @Override
        public Dialog onCreateDialog(Bundle state) {
            return new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.menu_reset_to_defaults)
                    .setMessage(R.string.reset_message)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(
                            R.string.reset_action,
                            (dialog, which) -> WallpaperSettings.reset(requireContext()))
                    .create();
        }
    }

    void chooseWallpaper() {
        Intent preview =
                new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                        .putExtra(
                                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                                new ComponentName(this, HackerWallpaperService.class));
        if (!launch(preview) && !launch(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)))
            Toast.makeText(this, R.string.picker_unavailable, Toast.LENGTH_LONG).show();
    }

    private boolean launch(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            return false;
        }
    }

    public static class SettingsFragment extends PreferenceFragmentCompat
            implements SharedPreferences.OnSharedPreferenceChangeListener {
        private SharedPreferences prefs;
        private WallpaperSettings displayed;

        @Override
        public void onCreatePreferences(Bundle state, String rootKey) {
            prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
            WallpaperSettings.repair(requireContext());
            setPreferencesFromResource(R.xml.prefs, rootKey);
            findPreference(PICKER)
                    .setOnPreferenceClickListener(
                            pref -> {
                                ((SettingsActivity) requireActivity()).chooseWallpaper();
                                return true;
                            });
        }

        @Override
        public void onStart() {
            super.onStart();
            prefs.registerOnSharedPreferenceChangeListener(this);
            refresh();
        }

        @Override
        public void onStop() {
            prefs.unregisterOnSharedPreferenceChangeListener(this);
            displayed = null;
            super.onStop();
        }

        @Override
        public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
            refresh();
        }

        private void refresh() {
            // One edit (especially a reset) can notify once per key, all with the same values.
            WallpaperSettings settings = read(requireContext());
            if (settings.equals(displayed)) return;
            displayed = settings;
            CharacterMode mode = settings.mode();
            WallpaperSettings.Trail trail = settings.trail();
            WallpaperSettings.Motion motion = settings.motion();
            SeekBarPreference bits = findPreference(BITS);
            bits.setTitle(mode.countTitle());
            bits.setSummary(mode.countSummary());
            bits.setEnabled(mode != CharacterMode.EXACT);
            bits.setValue(trail.numBits());
            this.<SeekBarPreference>findPreference(SIZE).setValue(trail.textSize());
            this.<SeekBarPreference>findPreference(FALL).setValue(motion.fallingSpeed());
            SeekBarPreference change = findPreference(CHANGE);
            change.setTitle(mode.changeSpeedTitle());
            change.setSummary(mode.changeSpeedSummary(motion.stepped()));
            change.setEnabled(mode != CharacterMode.EXACT || motion.stepped());
            change.setValue(motion.changeBitSpeed());
            CheckBoxPreference steps = findPreference(STEPPED);
            steps.setChecked(motion.stepped());
            steps.setSummary(
                    mode == CharacterMode.EXACT
                            ? R.string.exact_stepped_summary
                            : R.string.stepped_summary);
            this.<SeekBarPreference>findPreference(FADE).setValue(trail.fadeSpeed());
            this.<CheckBoxPreference>findPreference(DEPTH).setChecked(trail.depth());
            this.<CheckBoxPreference>findPreference(HIGHLIGHT)
                    .setChecked(settings.highlight().enabled());
            this.<SeekBarPreference>findPreference(HIGHLIGHT_COUNT)
                    .setValue(settings.highlight().count());
            this.<CharacterSetPreference>findPreference(CHARACTERS).showMode(mode);
            ColorPreference foreground = findPreference(FOREGROUND);
            foreground.setTitle(mode.foregroundTitle());
            foreground.showColor(settings.colors().foreground());
            this.<ColorPreference>findPreference(BACKGROUND)
                    .showColor(settings.colors().background());
        }

        @Override
        public void onDisplayPreferenceDialog(Preference preference) {
            var manager = getChildFragmentManager();
            if (manager.isStateSaved() || manager.findFragmentByTag("editor") != null) return;
            DialogFragment dialog;
            if (preference instanceof CharacterSetPreference)
                dialog = new CharacterSetPreferenceDialogFragment();
            else if (preference instanceof ColorPreference)
                dialog = ColorDialogFragment.create(preference.getKey());
            else {
                super.onDisplayPreferenceDialog(preference);
                return;
            }
            dialog.showNow(manager, "editor");
        }
    }
}
