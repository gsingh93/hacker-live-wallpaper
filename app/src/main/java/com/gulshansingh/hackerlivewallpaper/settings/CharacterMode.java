// SPDX-License-Identifier: GPL-3.0-only

package com.gulshansingh.hackerlivewallpaper.settings;

import androidx.annotation.StringRes;

import com.gulshansingh.hackerlivewallpaper.R;

import java.util.Map;

public enum CharacterMode {
    BINARY("Binary", R.string.binary, null, "01"),
    MATRIX("Matrix", R.string.matrix, null, "ｱｲｳｴｵｶｷｸｹｺｻｼｽｾｿﾀﾁﾂﾃﾄﾅﾆﾇﾈﾉﾊﾋﾌﾍﾎﾏﾐﾑﾒﾓﾔﾕﾖﾗﾘﾙﾚﾛﾜﾝ"),
    RANDOM("Custom (random characters)", R.string.random_chars, "custom_character_set", ""),
    EXACT("Custom (exact text)", R.string.exact_text, "custom_character_string", "");

    public final String id;
    public final int label;
    public final String key;
    private final String symbols;

    CharacterMode(String id, int label, String key, String symbols) {
        this.id = id;
        this.label = label;
        this.key = key;
        this.symbols = symbols;
    }

    @StringRes
    public int countTitle() {
        return this == BINARY ? R.string.number_of_bits : R.string.number_of_characters;
    }

    @StringRes
    public int countSummary() {
        return switch (this) {
            case BINARY -> R.string.bits_summary;
            case EXACT -> R.string.exact_count_summary;
            default -> R.string.characters_summary;
        };
    }

    @StringRes
    public int changeSpeedTitle() {
        return switch (this) {
            case BINARY -> R.string.bit_change_speed;
            case EXACT -> R.string.step_speed;
            default -> R.string.character_change_speed;
        };
    }

    @StringRes
    public int changeSpeedSummary(boolean stepped) {
        return switch (this) {
            case BINARY -> stepped ? R.string.bit_step_summary : R.string.bit_change_summary;
            case EXACT -> stepped ? R.string.step_speed_summary : R.string.step_disabled_summary;
            default ->
                    stepped ? R.string.character_step_summary : R.string.character_change_summary;
        };
    }

    @StringRes
    public int foregroundTitle() {
        return this == BINARY
                ? R.string.bit_color_dialog_title
                : R.string.character_color_dialog_title;
    }

    public boolean custom() {
        return key != null;
    }

    public static CharacterMode parse(Object value) {
        if ("Custom".equals(value)) return RANDOM;
        for (CharacterMode mode : values()) if (mode.id.equals(value)) return mode;
        return BINARY;
    }

    public String text(Map<String, ?> values) {
        return custom() && values.get(key) instanceof String s ? Graphemes.storedText(s) : symbols;
    }
}
