// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper.settings;

import android.content.Context;
import android.util.AttributeSet;

import androidx.preference.DialogPreference;

public class CharacterSetPreference extends DialogPreference {
    public CharacterSetPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void showMode(CharacterMode mode) {
        setSummary(mode.label);
    }
}
