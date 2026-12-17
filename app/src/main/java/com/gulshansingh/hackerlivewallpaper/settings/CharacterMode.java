package com.gulshansingh.hackerlivewallpaper.settings;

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

    public boolean custom() {
        return key != null;
    }

    public static CharacterMode parse(Object value) {
        if ("Custom".equals(value)) return RANDOM;
        for (CharacterMode mode : values()) if (mode.id.equals(value)) return mode;
        return BINARY;
    }

    public String text(Map<String, ?> values) {
        return custom() && values.get(key) instanceof String s
                ? Graphemes.limit(s, Graphemes.LIMIT)
                : symbols;
    }
}
