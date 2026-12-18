package com.gulshansingh.hackerlivewallpaper.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;

import androidx.preference.PreferenceManager;

import com.gulshansingh.hackerlivewallpaper.R;

import java.util.Map;

public record WallpaperSettings(
        CharacterMode mode,
        String text,
        int numBits,
        int textSize,
        int fallingSpeed,
        int changeBitSpeed,
        int foreground,
        int background,
        boolean depth) {
    public static final String MODE = "character_set_name";
    public static final String FOREGROUND = "bit_color";
    public static final String BACKGROUND = "background_color";
    public static final String BITS = "num_bits";
    public static final String SIZE = "text_size";
    public static final String FALL = "falling_speed";
    public static final String CHANGE = "change_bit_speed";
    public static final String DEPTH = "enable_depth";

    public static void reset(Context context) {
        SharedPreferences.Editor editor =
                PreferenceManager.getDefaultSharedPreferences(context).edit();
        for (String key :
                new String[] {MODE, BITS, SIZE, FALL, CHANGE, FOREGROUND, BACKGROUND, DEPTH})
            editor.remove(key);
        for (CharacterMode mode : CharacterMode.values())
            if (mode.custom()) editor.remove(mode.key);
        editor.apply();
    }

    public static WallpaperSettings read(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        Reader reader = new Reader(context.getResources(), prefs.getAll(), prefs.edit());
        CharacterMode mode = CharacterMode.parse(reader.values.get(MODE));
        for (CharacterMode option : CharacterMode.values()) {
            if (option.custom()
                    && reader.values.containsKey(option.key)
                    && !(reader.values.get(option.key) instanceof String))
                reader.edit.remove(option.key);
        }
        String text = mode.text(reader.values);
        if (!Graphemes.visible(text)) {
            mode = CharacterMode.BINARY;
            text = mode.text(reader.values);
        }
        if (!mode.id.equals(reader.values.get(MODE))) reader.edit.putString(MODE, mode.id);
        boolean depth = !(reader.values.get(DEPTH) instanceof Boolean enabled) || enabled;
        if (!Boolean.valueOf(depth).equals(reader.values.get(DEPTH)))
            reader.edit.putBoolean(DEPTH, depth);

        WallpaperSettings settings =
                new WallpaperSettings(
                        mode,
                        text,
                        reader.range(
                                BITS,
                                R.integer.default_num_bits,
                                R.integer.min_bits,
                                R.integer.max_bits),
                        reader.range(
                                SIZE,
                                R.integer.default_text_size,
                                R.integer.min_size,
                                R.integer.max_size),
                        reader.range(
                                FALL,
                                R.integer.default_falling_speed,
                                R.integer.min_speed,
                                R.integer.max_speed),
                        reader.range(
                                CHANGE,
                                R.integer.default_change_bit_speed,
                                R.integer.min_speed,
                                R.integer.max_speed),
                        reader.color(FOREGROUND, context.getColor(R.color.default_bit_color)),
                        reader.color(
                                BACKGROUND, context.getColor(R.color.default_background_color)),
                        depth);
        reader.edit.apply();
        return settings;
    }

    private record Reader(
            Resources resources, Map<String, ?> values, SharedPreferences.Editor edit) {
        int range(String key, int fallback, int min, int max) {
            int raw = values.get(key) instanceof Integer n ? n : resources.getInteger(fallback);
            return repair(
                    key,
                    Math.max(resources.getInteger(min), Math.min(resources.getInteger(max), raw)));
        }

        int color(String key, int fallback) {
            return repair(key, 0xff000000 | (values.get(key) instanceof Integer n ? n : fallback));
        }

        int repair(String key, int value) {
            if (!Integer.valueOf(value).equals(values.get(key))) edit.putInt(key, value);
            return value;
        }
    }
}
