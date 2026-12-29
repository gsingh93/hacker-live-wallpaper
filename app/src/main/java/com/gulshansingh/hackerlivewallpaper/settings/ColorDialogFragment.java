// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper.settings;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.preference.PreferenceManager;

import com.gulshansingh.hackerlivewallpaper.R;
import com.skydoves.colorpickerview.ColorPickerView;
import com.skydoves.colorpickerview.listeners.ColorListener;

import java.util.regex.Pattern;

public class ColorDialogFragment extends DialogFragment
        implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final Pattern RGB = Pattern.compile("#?[0-9a-fA-F]{6}");
    private String hexDraft;
    private boolean updatingHex;
    private SharedPreferences prefs;
    private String key;
    private View content;
    private int color;
    private boolean edited;
    private int wheelColor;

    public static ColorDialogFragment create(String key) {
        ColorDialogFragment fragment = new ColorDialogFragment();
        Bundle args = new Bundle();
        args.putString("key", key);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public Dialog onCreateDialog(Bundle state) {
        key = requireArguments().getString("key");
        prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
        edited = state != null && state.getBoolean("edited");
        WallpaperSettings settings = WallpaperSettings.read(requireContext());
        color = edited ? state.getInt("color") : savedColor(settings);
        wheelColor = edited ? state.getInt("wheelColor") : color;
        hexDraft = edited ? state.getString("hexDraft") : null;
        View root = View.inflate(requireContext(), R.layout.color_dialog, null);
        content = root;
        ColorPickerView picker = content.findViewById(R.id.wheel);
        // Crossing the center of the wheel changes saturation, never the user's brightness.
        picker.setResetBrightnessOnLowSaturation(false);
        picker.attachBrightnessSlider(content.findViewById(R.id.brightness));
        picker.setColorListener(
                (ColorListener)
                        (value, fromUser) -> {
                            // The wheel posts touch notifications, even with zero debounce.
                            if (!fromUser || content != root) return;
                            edited = true;
                            hexDraft = null;
                            wheelColor = picker.getPureColor();
                            color = value | 0xff000000;
                            showPreview();
                        });
        showSelection();
        EditText hex = root.findViewById(R.id.color_hex);
        hex.addTextChangedListener(
                new TextWatcher() {
                    @Override
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {}

                    @Override
                    public void onTextChanged(CharSequence s, int start, int before, int count) {}

                    @Override
                    public void afterTextChanged(Editable text) {
                        if (updatingHex || content != root) return;
                        edited = true;
                        hexDraft = text.toString();
                        if (!validHex()) {
                            updateHint();
                            return;
                        }
                        // Keep the typed RGB exact even if the wheel rounds it to a nearby pixel.
                        color =
                                wheelColor =
                                        Color.parseColor(
                                                hexDraft.startsWith("#")
                                                        ? hexDraft
                                                        : "#" + hexDraft);
                        showSelection();
                    }
                });
        return new AlertDialog.Builder(requireContext())
                .setTitle(
                        WallpaperSettings.FOREGROUND.equals(key)
                                ? settings.mode().foregroundTitle()
                                : R.string.background_color_dialog_title)
                .setView(content)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(
                        android.R.string.ok,
                        (dialog, which) -> {
                            if (edited && validHex()) prefs.edit().putInt(key, color).apply();
                        })
                .create();
    }

    private int savedColor(WallpaperSettings settings) {
        return WallpaperSettings.FOREGROUND.equals(key)
                ? settings.colors().foreground()
                : settings.colors().background();
    }

    private boolean validHex() {
        return hexDraft == null || RGB.matcher(hexDraft).matches();
    }

    private void updateHint() {
        boolean valid = validHex();
        TextView hint = content.findViewById(R.id.color_hint);
        hint.setText(valid ? R.string.zero_brightness : R.string.invalid_hex);
        hint.setVisibility(!valid || color == Color.BLACK ? View.VISIBLE : View.INVISIBLE);
        if (getDialog() instanceof AlertDialog dialog
                && dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(valid);
    }

    private void showPreview() {
        String hex = ColorPreference.hex(color);
        View swatch = content.findViewById(R.id.swatch);
        swatch.setBackgroundColor(color);
        swatch.setContentDescription(getString(R.string.selected_color, hex));
        EditText field = content.findViewById(R.id.color_hex);
        String display = hexDraft == null ? hex : hexDraft;
        if (!TextUtils.equals(display, field.getText())) {
            updatingHex = true;
            field.setText(display);
            field.setSelection(display.length());
            updatingHex = false;
        }
        updateHint();
    }

    private void showSelection() {
        showPreview();
        ColorPickerView picker = content.findViewById(R.id.wheel);
        // RGB black carries no hue. Restore the wheel independently of the slider.
        picker.setInitialColor(wheelColor);
        if (wheelColor != color) {
            View root = content;
            float[] hsv = new float[3];
            Color.colorToHSV(color, hsv);
            picker.post(
                    () -> {
                        if (content != root) return;
                        picker.getBrightnessSlider().setSelectorByHalfSelectorPosition(hsv[2]);
                        picker.fireColorListener(color, false);
                    });
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        prefs.registerOnSharedPreferenceChangeListener(this);
        refresh();
        updateHint();
    }

    @Override
    public void onStop() {
        prefs.unregisterOnSharedPreferenceChangeListener(this);
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        if (content != null) {
            content.<ColorPickerView>findViewById(R.id.wheel).setColorListener(null);
            content = null;
        }
        super.onDestroyView();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences preferences, String changedKey) {
        if (changedKey == null
                || key.equals(changedKey)
                || WallpaperSettings.MODE.equals(changedKey)) refresh();
    }

    private void refresh() {
        WallpaperSettings settings = WallpaperSettings.read(requireContext());
        if (WallpaperSettings.FOREGROUND.equals(key))
            requireDialog().setTitle(settings.mode().foregroundTitle());
        if (edited) return;
        int latest = savedColor(settings);
        if (color == latest) return;
        wheelColor = color = latest;
        showSelection();
    }

    @Override
    public void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("color", color);
        out.putInt("wheelColor", wheelColor);
        out.putBoolean("edited", edited);
        out.putString("hexDraft", hexDraft);
    }
}
