package com.gulshansingh.hackerlivewallpaper.settings;

import android.icu.lang.UCharacter;
import android.icu.lang.UProperty;
import android.icu.text.BreakIterator;
import android.text.InputFilter;

import java.util.ArrayList;
import java.util.Locale;

public final class Graphemes {
    private Graphemes() {}

    public static final int LIMIT = 1024;
    private static final char JOINER = '\u200d';

    // Older Android ICU releases can put boundaries inside joined emoji.
    private static int next(BreakIterator iterator, String text) {
        int end;
        do {
            end = iterator.next();
        } while (end > 0
                && end < text.length()
                && (text.charAt(end - 1) == JOINER || text.charAt(end) == JOINER));
        return end;
    }

    public static String[] split(String text) {
        BreakIterator iterator = BreakIterator.getCharacterInstance(Locale.ROOT);
        iterator.setText(text);
        ArrayList<String> parts = new ArrayList<>();
        int start = 0;
        for (int end = next(iterator, text);
                end != BreakIterator.DONE;
                end = next(iterator, text)) {
            parts.add(text.substring(start, end));
            start = end;
        }
        return parts.toArray(new String[0]);
    }

    public static String limit(String text, int max) {
        if (text.length() <= max) return text;
        BreakIterator iterator = BreakIterator.getCharacterInstance(Locale.ROOT);
        iterator.setText(text);
        int fit = 0;
        for (int end = next(iterator, text);
                end != BreakIterator.DONE && end <= max;
                end = next(iterator, text)) fit = end;
        return text.substring(0, fit);
    }

    public static boolean visible(String text) {
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            if (!Character.isWhitespace(cp)
                    && !Character.isSpaceChar(cp)
                    && !Character.isISOControl(cp)
                    && !UCharacter.hasBinaryProperty(cp, UProperty.DEFAULT_IGNORABLE_CODE_POINT))
                return true;
            i += Character.charCount(cp);
        }
        return false;
    }

    public static final InputFilter FILTER =
            (source, start, end, dest, from, to) -> {
                int room = LIMIT - dest.length() + to - from;
                if (start == end || end - start <= room) return null;
                String accepted = limit(source.subSequence(start, end).toString(), room);
                // Rejecting a replacement must leave the selection intact.
                return accepted.isEmpty()
                        ? dest.subSequence(from, to)
                        : source.subSequence(start, start + accepted.length());
            };
}
