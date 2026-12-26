package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssParsingUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/** The values of CSS {@code hyphenate-character} and {@code hyphenate-limit-chars}. */
public final class Hyphenate {

    private Hyphenate() {
    }

    /**
     * {@code hyphenate-limit-chars: [auto | <integer>]{1,3}}: the shortest word divided, and the characters it keeps
     * before and after. 0 is {@code auto}: 5, 2 and 2.
     */
    public record Limits(int word, int before, int after) {

        public static final Limits AUTO = new Limits(0, 0, 0);

        @Nullable
        public static Limits parse(String raw) {
            List<String> words = CssParsingUtil.splitTopLevelSpaces(raw.trim().toLowerCase(Locale.ROOT));
            if (words.isEmpty() || words.size() > 3) return null;
            int[] out = new int[3];
            for (int i = 0; i < words.size(); i++) {
                if (words.get(i).equals("auto")) continue;
                if (!words.get(i).matches("[0-9]{1,4}")) return null;
                out[i] = Integer.parseInt(words.get(i));
            }
            // One number for before is for after too
            if (words.size() == 2) out[2] = out[1];
            return new Limits(out[0], out[1], out[2]);
        }

        @Override
        public String toString() {
            return one(word) + " " + one(before) + " " + one(after);
        }

        private static String one(int n) {
            return n == 0 ? "auto" : String.valueOf(n);
        }
    }

    /** {@code hyphenate-character: auto | <string>}; an empty string divides with no mark. */
    public record Mark(@Nullable String text) {

        public static final Mark AUTO = new Mark(null);

        @Nullable
        public static Mark parse(String raw) {
            String value = raw.trim();
            if (value.equalsIgnoreCase("auto")) return AUTO;
            String string = TextOverflow.string(value);
            return string == null ? null : new Mark(string);
        }

        @Override
        public String toString() {
            return text == null ? "auto" : CssStrings.write(text);
        }
    }
}
