package com.gulshansingh.hackerlivewallpaper;

import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.*;

import android.app.WallpaperManager;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import androidx.fragment.app.DialogFragment;
import androidx.preference.*;

import com.gulshansingh.hackerlivewallpaper.settings.*;

public class SettingsActivity extends AppCompatActivity {
    // Both launcher and wallpaper preview can host a settings window.
    private static WallpaperSettings applied;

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
        if (applied == null) applied = read(this);
        if (state == null)
            getSupportFragmentManager()
                    .beginTransaction()
                    .add(R.id.fragment_container, new SettingsFragment())
                    .commit();
    }

    private void applyChanges() {
        WallpaperSettings current = read(this);
        if (!current.equals(applied)) {
            BitSequence.configure(this);
            HackerWallpaperService.reset();
            applied = current;
        }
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
        if (item.getItemId() != R.id.menu_reset_to_defaults)
            return super.onOptionsItemSelected(item);
        PreferenceManager.getDefaultSharedPreferences(this).edit().clear().apply();
        ((SettingsFragment) getSupportFragmentManager().findFragmentById(R.id.fragment_container))
                .refresh();
        return true;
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

        @Override
        public void onCreatePreferences(Bundle state, String rootKey) {
            prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
            read(requireContext());
            setPreferencesFromResource(R.xml.prefs, rootKey);
            findPreference("set_as_wallpaper")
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
            super.onStop();
        }

        @Override
        public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
            refresh();
        }

        void refresh() {
            WallpaperSettings settings = read(requireContext());
            SeekBarPreference bits = findPreference(BITS);
            bits.setEnabled(settings.mode() != CharacterMode.EXACT);
            bits.setValue(settings.numBits());
            this.<SeekBarPreference>findPreference(SIZE).setValue(settings.textSize());
            this.<SeekBarPreference>findPreference(FALL).setValue(settings.fallingSpeed());
            this.<SeekBarPreference>findPreference(CHANGE).setValue(settings.changeBitSpeed());
            this.<CheckBoxPreference>findPreference(DEPTH).setChecked(settings.depth());
            this.<CharacterSetPreference>findPreference("character_set_prefs")
                    .showMode(settings.mode());
            this.<ColorPreference>findPreference(FOREGROUND).showColor(settings.foreground());
            this.<ColorPreference>findPreference(BACKGROUND).showColor(settings.background());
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
