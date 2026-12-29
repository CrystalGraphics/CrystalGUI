package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/CSSAnimation-effect.tentative.html}. */
final class CssAnimationEffect extends CssPage {

    CssAnimationEffect() {
        super("css/css-animations/CSSAnimation-effect.tentative.html",
                "@keyframes anim { from { margin-left: 0px; } to { margin-left: 100px; } }");
        css("Setting a null effect on a running animation fires an animationend event", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            animation.currentTime(50 * SEC);
            animation.effect(null);
            assertEquals(PlayState.FINISHED, animation.playState());
            assertStyle(div, "margin-left", "0px");
            waitFor(div, AnimationPhase.START, AnimationPhase.END);
        });
        css("Replacing an animation's effect with an effect that targets a different property should update both properties", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            animation.currentTime(50 * SEC);
            animation.effect(new KeyframeEffect(div, List.of(Keyframe.of().set("left", "0px"), Keyframe.of().set("left", "100px")),
                    EffectTiming.of(100 * SEC)));
            assertStyle(div, "margin-left", "0px");
            assertStyle(div, "left", "50px");
        });
        css("Replacing an animation's effect with a shorter one that should have already finished, the animation finishes immediately", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            animation.currentTime(50 * SEC);
            animation.effect(new KeyframeEffect(div, List.of(Keyframe.of().set("left", "0px"), Keyframe.of().set("left", "100px")),
                    EffectTiming.of(20 * SEC)));
            assertEquals(PlayState.FINISHED, animation.playState());
        });
        css("A play-pending animation's effect whose effect is replaced still exits the pending state", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            assertTrue(animation.pending());
            animation.effect(new KeyframeEffect(div, List.of(Keyframe.of().set("left", "0px"), Keyframe.of().set("left", "100px")),
                    EffectTiming.of(100 * SEC)));
            assertTrue(animation.pending());
            ready(animation);
            assertFalse(animation.pending());
        });
        css("CSS animation events are dispatched at the original element even after setting an effect with a different target element", () -> {
            UIElement one = addDiv();
            UIElement two = addDiv();
            style(one, "animation", "anim 100s");
            Animation animation = one.getAnimations().get(0);
            animation.effect(new KeyframeEffect(two, List.of(Keyframe.of().set("left", "0px"), Keyframe.of().set("left", "100px")),
                    EffectTiming.of(100 * SEC)));
            waitFor(one, AnimationPhase.START);
            assertSame(two, ((KeyframeEffect) animation.effect()).target());
            frames(2);
            assertEquals(List.of(), heard(two));
        });
        css("After replacing a finished animation's effect with a longer one it fires an animationstart event", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            animation.finish();
            waitFor(div, AnimationPhase.START, AnimationPhase.END);
            animation.effect(new KeyframeEffect(div, List.of(Keyframe.of().set("left", "0px"), Keyframe.of().set("left", "100px")),
                    EffectTiming.of(200 * SEC)));
            waitFor(div, AnimationPhase.START);
        });
        css("Setting animation-composition sets the composite property on the effect", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            style(div, "animation-composition", "add");
            assertEquals(Composite.ADD, ((KeyframeEffect) div.getAnimations().get(0).effect()).composite());
        });
    }
}
