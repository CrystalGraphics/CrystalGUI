package com.crystalgui.style.property.visual;

import java.util.Locale;
import javax.annotation.Nullable;

import com.crystalgui.style.property.StyleValue;

/**
 * CSS {@code background-repeat} and {@code mask-repeat}: how a tile repeats, across and down.
 *
 * <pre>{@code
 * background-repeat: no-repeat;     // once
 * background-repeat: repeat-x;      // a row
 * background-repeat: space round;   // across with air between whole tiles, down resized to a whole number
 * }</pre>
 */
public record BackgroundRepeat(Mode x, Mode y) {

    /** One direction's. */
    public enum Mode {
        REPEAT, NO_REPEAT, ROUND, SPACE
    }

    public static final BackgroundRepeat REPEAT = new BackgroundRepeat(Mode.REPEAT, Mode.REPEAT);
    public static final BackgroundRepeat REPEAT_X = new BackgroundRepeat(Mode.REPEAT, Mode.NO_REPEAT);
    public static final BackgroundRepeat REPEAT_Y = new BackgroundRepeat(Mode.NO_REPEAT, Mode.REPEAT);
    public static final BackgroundRepeat NO_REPEAT = new BackgroundRepeat(Mode.NO_REPEAT, Mode.NO_REPEAT);
    public static final BackgroundRepeat ROUND = new BackgroundRepeat(Mode.ROUND, Mode.ROUND);
    public static final BackgroundRepeat SPACE = new BackgroundRepeat(Mode.SPACE, Mode.SPACE);

    /** One word, or two as across then down, or null. */
    @Nullable
    public static BackgroundRepeat parse(String raw) {
        String[] words = raw.trim().toLowerCase(Locale.ROOT).split("\\s+");
        if (words.length == 1) {
            if (words[0].equals("repeat-x")) return REPEAT_X;
            if (words[0].equals("repeat-y")) return REPEAT_Y;
        }
        if (words.length > 2) return null;
        Mode x = mode(words[0]), y = mode(words[words.length - 1]);
        return x == null || y == null ? null : new BackgroundRepeat(x, y);
    }

    /** Whether {@code word} can start or follow in a value. */
    static boolean keyword(String word) {
        return word.equals("repeat-x") || word.equals("repeat-y") || mode(word) != null;
    }

    @Nullable
    private static Mode mode(String word) {
        return switch (word) {
            case "repeat" -> Mode.REPEAT;
            case "no-repeat" -> Mode.NO_REPEAT;
            case "round" -> Mode.ROUND;
            case "space" -> Mode.SPACE;
            default -> null;
        };
    }

    public boolean across() {
        return x != Mode.NO_REPEAT;
    }

    public boolean down() {
        return y != Mode.NO_REPEAT;
    }

    @Override
    public String toString() {
        if (equals(REPEAT_X)) return "repeat-x";
        if (equals(REPEAT_Y)) return "repeat-y";
        String across = x.name().toLowerCase(Locale.ROOT).replace('_', '-');
        return x == y ? across : across + " " + y.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static final class Value extends StyleValue<BackgroundRepeat> {
        public Value(String raw) {
            super(raw);
        }

        @Override
        protected @Nullable BackgroundRepeat doCompute(String raw) {
            return parse(raw);
        }
    }
}
