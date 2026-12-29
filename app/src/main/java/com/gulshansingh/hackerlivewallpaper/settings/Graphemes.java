// SPDX-License-Identifier: GPL-3.0-only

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

    // Older ICU can split emoji before a skin tone or after a ZWJ. Never join ordinary text
    // across an ICU boundary (for example, Latin letters separated by a ZWJ).
    private static int next(BreakIterator iterator, String text) {
        int end = iterator.next();
        while (end > 0 && end < text.length()) {
            int next = text.codePointAt(end);
            boolean modifier = isSkinTone(next) && pictograph(text.codePointBefore(end));
            boolean joined =
                    text.charAt(end - 1) == JOINER
                            && pictograph(next)
                            && followsPictograph(text, end - 1);
            if (!modifier && !joined) break;
            end = iterator.next();
        }
        return end;
    }

    private static boolean followsPictograph(String text, int offset) {
        while (offset > 0) {
            int cp = text.codePointBefore(offset);
            if (cp != 0xfe0f && !isSkinTone(cp)) return pictograph(cp);
            offset -= Character.charCount(cp);
        }
        return false;
    }

    private static boolean isSkinTone(int cp) {
        return cp >= 0x1f3fb && cp <= 0x1f3ff;
    }

    private static boolean pictograph(int cp) {
        // Older ICU versions lack Extended_Pictographic. Cover the emoji
        // blocks used by joined sequences without including ASCII keycaps.
        return (cp >= 0x1f300 && cp <= 0x1faff) || (cp >= 0x2600 && cp <= 0x27bf);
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

    // Only skip leading blank clusters if a legacy value would otherwise
    // lose every visible character. Never rewrite the original preference.
    static String storedText(String text) {
        String prefix = limit(text, LIMIT);
        if (text.length() <= LIMIT || visible(prefix)) return prefix;
        BreakIterator iterator = BreakIterator.getCharacterInstance(Locale.ROOT);
        iterator.setText(text);
        int start = 0;
        for (int end = next(iterator, text);
                end != BreakIterator.DONE;
                end = next(iterator, text)) {
            if (visible(text.substring(start, end))) return limit(text.substring(start), LIMIT);
            start = end;
        }
        return prefix;
    }

    public static boolean visible(String text) {
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            if (cp != 0x2800
                    && !Character.isWhitespace(cp)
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
