package com.crystalgui.style.animation;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code animation-trigger}: what a {@code timeline-trigger} does to an animation as it activates and, with a
 * second action, deactivates.
 *
 * <pre>{@code
 * .card { timeline-trigger: --seen view() contain; animation: rise 300ms both;
 *         animation-trigger: --seen play-forwards play-backwards; }
 * }</pre>
 */
public record AnimationTrigger(String name, Action in, Action out, @Nullable TimelineTrigger object) {

    /** One a stylesheet names: the {@code timeline-trigger} it follows is found by its name. */
    public AnimationTrigger(String name, Action in, Action out) {
        this(name, in, out, null);
    }

    public enum Action { NONE, PLAY, PLAY_ONCE, PLAY_FORWARDS, PLAY_BACKWARDS, PAUSE, RESET, REPLAY }

    /** One {@code animation-trigger} item: null for {@code none} or where it is neither. */
    @Nullable
    public static AnimationTrigger parse(String item) {
        List<String> words = AnimationList.split(item.trim(), ' ');
        if (words.size() < 2 || words.size() > 3 || !words.get(0).startsWith("--")) return null;
        Action in = action(words.get(1));
        Action out = words.size() == 3 ? action(words.get(2)) : Action.NONE;
        return in == null || out == null ? null : new AnimationTrigger(words.get(0), in, out);
    }

    @Nullable
    private static Action action(String word) {
        for (Action action : Action.values()) {
            if (action.name().replace('_', '-').equals(word.toUpperCase(Locale.ROOT).replace('_', '!'))) return action;
        }
        return null;
    }
}
