package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;

final class KeyframeEffectComposite extends WaapiPage {

    KeyframeEffectComposite() {
        super("web-animations/interfaces/KeyframeEffect/composite.html");
        test("Default value", () -> {
            Animation animation = animate(createDiv(), 0);
            assertEquals(Composite.REPLACE, effect(animation).composite());
        });
        test("Change composite value", () -> {
            Animation animation = animate(createDiv(), 0);
            effect(animation).composite(Composite.ADD);
            assertEquals(Composite.ADD, effect(animation).composite());
        });
        test("Unspecified keyframe composite value when setting effect composite", () -> {
            Animation animation = animate(createDiv(), EffectTiming.of(0), Keyframe.at(1).set("left", "10px"));
            effect(animation).composite(Composite.ADD);
            assertNull(effect(animation).keyframes().get(0).composite());
        });
        test("Specified keyframe composite value when setting effect composite", () -> {
            Animation animation = animate(createDiv(), EffectTiming.of(0), Keyframe.at(1).set("left", "10px").composite(Composite.REPLACE));
            effect(animation).composite(Composite.ADD);
            assertEquals(Composite.REPLACE, effect(animation).keyframes().get(0).composite());
        });
    }

    private static KeyframeEffect effect(Animation animation) {
        return (KeyframeEffect) animation.effect();
    }
}
