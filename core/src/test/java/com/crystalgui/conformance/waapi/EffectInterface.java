package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import java.util.List;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

final class EffectInterface extends WaapiPage {

    EffectInterface() {
        super("web-animations/interfaces/Animation/effect.html");
        test("effect is set correctly.", () -> {
            Animation anim = Animation.idle(createDiv());
            anim.effect(null);
            assertNull(anim.effect());
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto());
            anim.effect(effect);
            assertSame(effect, anim.effect());
        });
        test("Clearing and setting Animation.effect should update the computed style of the target element", () -> {
            UIElement div = createDiv();
            Animation animation = animate(div, EffectTiming.auto().fill(EffectTiming.Fill.FORWARDS),
                    Keyframe.at(0).set("left", "100px"), Keyframe.at(1).set("left", "100px"));
            KeyframeEffect effect = (KeyframeEffect) animation.effect();
            assertEquals("100.0px", css(div, "left"));
            animation.effect(null);
            assertEquals("null", css(div, "left"));
            animation.effect(effect);
            assertEquals("100.0px", css(div, "left"));
        });
    }

    /** {@code getComputedStyle}: the computed value, written out; "null" where nothing sets it. */
    private String css(UIElement element, String property) {
        frame(0);
        return String.valueOf((Object) element.getStyle().getComputed(StylePropertyRegistry.byName(property)));
    }
}
