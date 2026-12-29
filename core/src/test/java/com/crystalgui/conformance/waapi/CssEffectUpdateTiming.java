package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/AnimationEffect-updateTiming.tentative.html}. */
final class CssEffectUpdateTiming extends CssPage {

    CssEffectUpdateTiming() {
        super("css/css-animations/AnimationEffect-updateTiming.tentative.html",
                "@keyframes anim-empty { }");
        css("AnimationEffect.updateTiming({ duration }) causes changes to the animation-duration to be ignored", () -> {
            UIElement div = addDiv("animation", "anim-empty 100s");
            KeyframeEffect effect = (KeyframeEffect) div.getAnimations().get(0).effect();
            effect.updateTiming(effect.timing().duration(2 * SEC));
            style(div, "animation-duration", "4s");
            style(div, "animation-delay", "6s");
            styleOf(div, "animation-name");
            assertEquals(2 * SEC, effect.timing().duration(), 0);
            assertEquals(6 * SEC, effect.timing().delay(), 0);
        });
        css("AnimationEffect.updateTiming({ iterations, direction }) causes changes to the animation-iteration-count and animation-direction to be ignored", () -> {
            UIElement div = addDiv("animation", "anim-empty 100s");
            KeyframeEffect effect = (KeyframeEffect) div.getAnimations().get(0).effect();
            effect.updateTiming(effect.timing().iterations(2).direction(EffectTiming.Direction.REVERSE));
            style(div, "animation-iteration-count", "4");
            style(div, "animation-direction", "alternate");
            style(div, "animation-delay", "6s");
            style(div, "animation-fill-mode", "both");
            styleOf(div, "animation-name");
            assertEquals(2, effect.timing().iterations(), 0);
            assertEquals(EffectTiming.Direction.REVERSE, effect.timing().direction());
            assertEquals(6 * SEC, effect.timing().delay(), 0);
            assertEquals(EffectTiming.Fill.BOTH, effect.timing().fill());
        });
        css("AnimationEffect.updateTiming({ delay, fill }) causes changes to the animation-delay and animation-fill-mode to be ignored", () -> {
            UIElement div = addDiv("animation", "anim-empty 100s");
            KeyframeEffect effect = (KeyframeEffect) div.getAnimations().get(0).effect();
            effect.updateTiming(effect.timing().delay(2 * SEC).fill(EffectTiming.Fill.BOTH));
            style(div, "animation-delay", "4s");
            style(div, "animation-fill-mode", "forwards");
            style(div, "animation-iteration-count", "6");
            style(div, "animation-direction", "reverse");
            styleOf(div, "animation-name");
            assertEquals(2 * SEC, effect.timing().delay(), 0);
            assertEquals(EffectTiming.Fill.BOTH, effect.timing().fill());
            assertEquals(6, effect.timing().iterations(), 0);
            assertEquals(EffectTiming.Direction.REVERSE, effect.timing().direction());
        });
        css("AnimationEffect.updateTiming() does override to changes from animation-* properties if there is an error", () -> {
            UIElement div = addDiv("animation", "anim-empty 100s");
            KeyframeEffect effect = (KeyframeEffect) div.getAnimations().get(0).effect();
            try {
                effect.updateTiming(effect.timing().duration(2 * SEC).iterations(-1));
                throw new AssertionError("a negative iteration count did not throw");
            } catch (IllegalArgumentException expected) {
            }
            style(div, "animation-duration", "4s");
            styleOf(div, "animation-name");
            assertEquals(4 * SEC, effect.timing().duration(), 0);
        });
        css("AnimationEffect properties that do not map to animation-* properties should not be changed when animation-* style is updated", () -> {
            UIElement div = addDiv("animation", "anim-empty 100s");
            KeyframeEffect effect = (KeyframeEffect) div.getAnimations().get(0).effect();
            effect.updateTiming(effect.timing().easing("steps(4)").endDelay(2 * SEC).iterationStart(4));
            style(div, "animation-duration", "6s");
            style(div, "animation-timing-function", "ease-in");
            styleOf(div, "animation-name");
            assertEquals(EffectTiming.auto().easing("steps(4)").easing(), effect.timing().easing());
            assertEquals(2 * SEC, effect.timing().endDelay(), 0);
            assertEquals(4, effect.timing().iterationStart(), 0);
        });
    }
}
