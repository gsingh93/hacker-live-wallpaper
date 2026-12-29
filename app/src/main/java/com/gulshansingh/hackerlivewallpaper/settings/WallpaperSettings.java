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
        boolean stepped,
        int fadeSpeed,
        int foreground,
        int background,
        boolean depth,
        boolean highlight,
        int highlightCount) {
    public static final String CHARACTERS = "character_set_prefs";
    public static final String PICKER = "set_as_wallpaper";
    public static final String MODE = "character_set_name";
    public static final String FOREGROUND = "bit_color";
    public static final String BACKGROUND = "background_color";
    public static final String BITS = "num_bits";
    public static final String SIZE = "text_size";
    public static final String FALL = "falling_speed";
    public static final String CHANGE = "change_bit_speed";
    public static final String STEPPED = "stepped_movement";
    public static final String FADE = "fade_speed";
    public static final String DEPTH = "enable_depth";
    // Keep the original switch key when upgrading from 1.9.0.
    public static final String HIGHLIGHT = "highlight_first_character";
    public static final String HIGHLIGHT_COUNT = "highlight_count";

    public static void reset(Context context) {
        SharedPreferences.Editor editor =
                PreferenceManager.getDefaultSharedPreferences(context).edit();
        decode(context, java.util.Collections.emptyMap()).writeTo(editor);
        for (CharacterMode mode : CharacterMode.values())
            if (mode.custom()) editor.remove(mode.key);
        editor.apply();
    }

    /** Read a validated snapshot without modifying storage or notifying listeners. */
    public static WallpaperSettings read(Context context) {
        return decode(context, PreferenceManager.getDefaultSharedPreferences(context).getAll());
    }

    /** Normalize legacy values before AndroidX reads typed preferences. */
    public static void repair(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        Map<String, ?> values = prefs.getAll();
        WallpaperSettings settings = decode(context, values);
        SharedPreferences.Editor editor = null;
        for (CharacterMode mode : CharacterMode.values()) {
            if (mode.custom()
                    && values.containsKey(mode.key)
                    && !(values.get(mode.key) instanceof String)) {
                if (editor == null) editor = prefs.edit();
                editor.remove(mode.key);
            }
        }
        if (!settings.mode.id.equals(values.get(MODE))
                || !Boolean.valueOf(settings.stepped).equals(values.get(STEPPED))
                || !Boolean.valueOf(settings.depth).equals(values.get(DEPTH))
                || !Boolean.valueOf(settings.highlight).equals(values.get(HIGHLIGHT))
                || !Integer.valueOf(settings.highlightCount).equals(values.get(HIGHLIGHT_COUNT))
                || !Integer.valueOf(settings.numBits).equals(values.get(BITS))
                || !Integer.valueOf(settings.textSize).equals(values.get(SIZE))
                || !Integer.valueOf(settings.fallingSpeed).equals(values.get(FALL))
                || !Integer.valueOf(settings.changeBitSpeed).equals(values.get(CHANGE))
                || !Integer.valueOf(settings.fadeSpeed).equals(values.get(FADE))
                || !Integer.valueOf(settings.foreground).equals(values.get(FOREGROUND))
                || !Integer.valueOf(settings.background).equals(values.get(BACKGROUND))) {
            if (editor == null) editor = prefs.edit();
            settings.writeTo(editor);
        }
        if (editor != null) editor.apply();
    }

    private void writeTo(SharedPreferences.Editor editor) {
        editor.putString(MODE, mode.id)
                .putInt(BITS, numBits)
                .putInt(SIZE, textSize)
                .putInt(FALL, fallingSpeed)
                .putInt(CHANGE, changeBitSpeed)
                .putBoolean(STEPPED, stepped)
                .putInt(FADE, fadeSpeed)
                .putInt(FOREGROUND, foreground)
                .putInt(BACKGROUND, background)
                .putBoolean(DEPTH, depth)
                .putBoolean(HIGHLIGHT, highlight)
                .putInt(HIGHLIGHT_COUNT, highlightCount);
    }

    private static WallpaperSettings decode(Context context, Map<String, ?> values) {
        Reader reader = new Reader(context.getResources(), values);
        CharacterMode mode = CharacterMode.parse(values.get(MODE));
        String text = mode.text(reader.values);
        if (!Graphemes.visible(text)) {
            mode = CharacterMode.BINARY;
            text = mode.text(reader.values);
        }

        boolean depth = !(reader.values.get(DEPTH) instanceof Boolean enabled) || enabled;
        return new WallpaperSettings(
                mode,
                text,
                reader.range(
                        BITS, R.integer.default_num_bits, R.integer.min_bits, R.integer.max_bits),
                reader.range(
                        SIZE, R.integer.default_text_size, R.integer.min_size, R.integer.max_size),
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
                Boolean.TRUE.equals(values.get(STEPPED)),
                reader.range(
                        FADE,
                        R.integer.default_fade_speed,
                        R.integer.min_fade_speed,
                        R.integer.max_fade_speed),
                reader.color(FOREGROUND, context.getColor(R.color.default_bit_color)),
                reader.color(BACKGROUND, context.getColor(R.color.default_background_color)),
                depth,
                Boolean.TRUE.equals(values.get(HIGHLIGHT)),
                reader.range(
                        HIGHLIGHT_COUNT,
                        R.integer.default_highlight_count,
                        R.integer.min_highlight_count,
                        R.integer.max_highlight_count));
    }

    private record Reader(Resources resources, Map<String, ?> values) {
        int range(String key, int fallback, int min, int max) {
            int raw = values.get(key) instanceof Integer n ? n : resources.getInteger(fallback);
            return Math.max(resources.getInteger(min), Math.min(resources.getInteger(max), raw));
        }

        int color(String key, int fallback) {
            return 0xff000000 | (values.get(key) instanceof Integer n ? n : fallback);
        }
    }
}
