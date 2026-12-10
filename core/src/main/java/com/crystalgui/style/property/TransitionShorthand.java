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
        return List.of(TRANSITION, TRANSITION_PROPERTY, TRANSITION_DURATION, TRANSITION_TIMING_FUNCTION, TRANSITION_DELAY);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        try {
            TransitionSpec.parse(value);
        } catch (IllegalArgumentException e) {
            CrystalGuiCore.LOGGER.warn(e.getMessage());     // which part, before the caller's "not taken"
            return false;
        }
        out.add(Shorthand.declaration(TRANSITION, value, important));
        for (StyleProperty<?> part : longhands().subList(1, 5)) out.add(Shorthand.initial(part, important));
        return true;
    }
}
