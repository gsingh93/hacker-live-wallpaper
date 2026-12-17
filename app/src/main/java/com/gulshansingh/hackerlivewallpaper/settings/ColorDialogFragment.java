package com.gulshansingh.hackerlivewallpaper.settings;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.preference.PreferenceManager;

import com.gulshansingh.hackerlivewallpaper.R;
import com.skydoves.colorpickerview.ColorPickerView;
import com.skydoves.colorpickerview.listeners.ColorListener;

public class ColorDialogFragment extends DialogFragment {
    private int color;
    private boolean edited;

    public static ColorDialogFragment create(String key) {
        ColorDialogFragment fragment = new ColorDialogFragment();
        Bundle args = new Bundle();
        args.putString("key", key);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public Dialog onCreateDialog(Bundle state) {
        String key = requireArguments().getString("key");
        boolean foreground = WallpaperSettings.FOREGROUND.equals(key);
        WallpaperSettings settings = WallpaperSettings.read(requireContext());
        color =
                state == null
                        ? (foreground ? settings.foreground() : settings.background())
                        : state.getInt("color");
        edited = state != null && state.getBoolean("edited");
        View view = View.inflate(requireContext(), R.layout.color_dialog, null);
        View swatch = view.findViewById(R.id.swatch);
        swatch.setBackgroundColor(color);
        ColorPickerView picker = view.findViewById(R.id.wheel);
        picker.attachBrightnessSlider(view.findViewById(R.id.brightness));
        picker.setColorListener(
                (ColorListener)
                        (value, fromUser) -> {
                            if (!fromUser) return;
                            edited = true;
                            color = value | 0xff000000;
                            swatch.setBackgroundColor(color);
                        });
        picker.setInitialColor(color);
        return new AlertDialog.Builder(requireContext())
                .setTitle(
                        foreground
                                ? R.string.bit_color_dialog_title
                                : R.string.background_color_dialog_title)
                .setView(view)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(
                        android.R.string.ok,
                        (dialog, which) -> {
                            if (edited)
                                PreferenceManager.getDefaultSharedPreferences(requireContext())
                                        .edit()
                                        .putInt(key, color)
                                        .apply();
                        })
                .create();
    }

    @Override
    public void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("color", color);
        out.putBoolean("edited", edited);
    }
}
