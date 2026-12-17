package com.gulshansingh.hackerlivewallpaper.settings;

import android.content.Context;
import android.util.AttributeSet;

import androidx.preference.DialogPreference;
import androidx.preference.PreferenceViewHolder;

import com.gulshansingh.hackerlivewallpaper.R;

public class ColorPreference extends DialogPreference {
    private int color;

    public ColorPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWidgetLayoutResource(R.layout.color_swatch);
    }

    public void showColor(int value) {
        if (value != color) {
            color = value;
            notifyChanged();
        }
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.findViewById(R.id.swatch).setBackgroundColor(color);
    }
}
