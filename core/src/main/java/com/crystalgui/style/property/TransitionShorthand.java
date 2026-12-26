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
        for (StyleProperty<?> part : longhands().subList(1, 5)) out.add(Shorthand.initial(part, important));
        // What the entries say, so `allow-discrete` in one is `transition-behavior` of that entry
        StringBuilder behaviors = new StringBuilder();
        for (TransitionSpec spec : specs) {
            if (behaviors.length() > 0) behaviors.append(", ");
            behaviors.append(spec.allowDiscrete() ? "allow-discrete" : "normal");
        }
        out.add(behaviors.length() == 0 ? Shorthand.initial(TRANSITION_BEHAVIOR, important)
                : Shorthand.declaration(TRANSITION_BEHAVIOR, behaviors.toString(), important));
        return true;
    }
}
