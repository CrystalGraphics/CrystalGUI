package com.crystalgui.style.property;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.transition.TransitionSpec;

import java.util.List;

import static com.crystalgui.style.property.StylePropertyRegistry.*;

/** {@code transition}: itself, and a reset of the longhands that would otherwise stay laid over it. */
final class TransitionShorthand implements Shorthand {

    @Override
    public String name() {
        return TRANSITION.name;
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(TRANSITION, TRANSITION_PROPERTY, TRANSITION_DURATION, TRANSITION_TIMING_FUNCTION, TRANSITION_DELAY,
                TRANSITION_BEHAVIOR);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<TransitionSpec> specs;
        try {
            specs = TransitionSpec.parse(value);
        } catch (IllegalArgumentException e) {
            CrystalGuiCore.LOGGER.warn(e.getMessage());     // which part, before the caller's "not taken"
            return false;
        }
        out.add(Shorthand.declaration(TRANSITION, value, important));
        List<List<String>> implied = TransitionSpec.implied(specs);
        out.add(part(TRANSITION_PROPERTY, implied.get(0), important));
        out.add(part(TRANSITION_DURATION, implied.get(1), important));
        out.add(part(TRANSITION_TIMING_FUNCTION, implied.get(2), important));
        out.add(part(TRANSITION_DELAY, implied.get(3), important));
        out.add(part(TRANSITION_BEHAVIOR, implied.get(4), important));
        return true;
    }

    private static StyleRule.Declaration part(StyleProperty<List<String>> property, List<String> items, boolean important) {
        return new StyleRule.Declaration(property, StyleValue.of(property.write(items), items), important);
    }
}
