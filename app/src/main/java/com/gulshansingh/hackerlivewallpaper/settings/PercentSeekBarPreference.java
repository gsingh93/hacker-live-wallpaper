// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper.settings;

import android.content.Context;
import android.text.InputFilter;
import android.util.AttributeSet;
import android.widget.TextView;

import androidx.preference.PreferenceViewHolder;
import androidx.preference.SeekBarPreference;

public class PercentSeekBarPreference extends SeekBarPreference {
    private static final InputFilter PERCENT =
            (src, start, end, dest, from, to) ->
                    start == end || src.charAt(end - 1) == '%'
                            ? null
                            : src.subSequence(start, end) + "%";

    public PercentSeekBarPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        TextView label = (TextView) holder.findViewById(androidx.preference.R.id.seekbar_value);
        label.setFilters(new InputFilter[] {PERCENT});
        super.onBindViewHolder(holder);
    }
}
