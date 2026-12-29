package com.crystalgui.style.animation;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * {@code animation: pulse 2s ease-in-out 0.5s infinite alternate, spin 1s linear}: each comma part sets every
 * longhand, the first time its duration and the second its delay, and the word that is no keyword its name.
 */
public final class AnimationShorthand implements Shorthand {

    private static final Set<String> DIRECTIONS = Set.of("normal", "reverse", "alternate", "alternate-reverse");
    private static final Set<String> FILLS = Set.of("none", "forwards", "backwards", "both");
    private static final Set<String> STATES = Set.of("running", "paused");

    @Override
    public String name() {
        return "animation";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.ANIMATION_NAME, StylePropertyRegistry.ANIMATION_DURATION,
                StylePropertyRegistry.ANIMATION_TIMING_FUNCTION, StylePropertyRegistry.ANIMATION_DELAY,
                StylePropertyRegistry.ANIMATION_ITERATION_COUNT, StylePropertyRegistry.ANIMATION_DIRECTION,
                StylePropertyRegistry.ANIMATION_FILL_MODE, StylePropertyRegistry.ANIMATION_PLAY_STATE,
                // Reset, never set here
                StylePropertyRegistry.ANIMATION_TIMELINE, StylePropertyRegistry.ANIMATION_RANGE_START,
                StylePropertyRegistry.ANIMATION_RANGE_END, StylePropertyRegistry.ANIMATION_TRIGGER,
                StylePropertyRegistry.ANIMATION_DELAY_END);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<List<String>> columns = new ArrayList<>();
        for (int i = 0; i < 8; i++) columns.add(new ArrayList<>());
        for (String one : AnimationList.split(value, ',')) {
            String[] part = {null, null, null, null, null, null, null, null};
            for (String token : AnimationList.split(one, ' ')) {
                String word = token.toLowerCase(Locale.ROOT);
                int at;
                if (AnimationSpec.time(token) != null) at = part[1] == null ? 1 : 3;
                // A second word of a kind already said is the name: `ease ease` plays `ease` eased
                else if (AnimationSpec.easing(token) != null && part[2] == null) at = 2;
                else if ((word.equals("infinite") || word.matches("\\d*\\.?\\d+")) && part[4] == null) at = 4;
                else if (DIRECTIONS.contains(word) && part[5] == null) at = 5;
                else if (FILLS.contains(word) && part[6] == null) at = 6;
                else if (STATES.contains(word) && part[7] == null) at = 7;
                else at = 0;
                if (part[at] != null) return false;
                part[at] = token;
            }
            String[] initial = {"none", "auto", "ease", "0s", "1", "normal", "none", "running"};
            for (int i = 0; i < 8; i++) columns.get(i).add(part[i] == null ? initial[i] : part[i]);
        }
        if (columns.get(0).isEmpty()) return false;
        List<StyleProperty<?>> longhands = longhands();
        List<StyleRule.Declaration> made = new ArrayList<>(13);
        for (int i = 0; i < 8; i++) {
            made.add(Shorthand.declaration(longhands.get(i), String.join(", ", columns.get(i)), important));
        }
        made.add(Shorthand.declaration(longhands.get(8), "auto", important));
        made.add(Shorthand.declaration(longhands.get(9), "normal", important));
        made.add(Shorthand.declaration(longhands.get(10), "normal", important));
        made.add(Shorthand.declaration(longhands.get(11), "none", important));
        made.add(Shorthand.declaration(longhands.get(12), "0s", important));
        for (StyleRule.Declaration one : made) if (one.value().compute() == null) return false;
        out.addAll(made);
        return true;
    }
}
