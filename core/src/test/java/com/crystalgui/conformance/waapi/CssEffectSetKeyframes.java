package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.List;

import com.crystalgui.style.sheet.KeyframesRule;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/KeyframeEffect-setKeyframes.tentative.html}. */
final class CssEffectSetKeyframes extends CssPage {

    CssEffectSetKeyframes() {
        super("css/css-animations/KeyframeEffect-setKeyframes.tentative.html",
                "@keyframes anim-simple { from { left: 0px } to { left: 100px } }");
        css("KeyframeEffect.setKeyframes() causes subsequent changes to @keyframes rules to be ignored", () -> {
            sheet.insertKeyframes("@keyframes anim-custom { to { left: 100px } }");
            KeyframesRule rule = sheet.keyframesRule("anim-custom");
            UIElement div = addDiv("animation", "anim-custom 100s");
            KeyframeEffect effect = (KeyframeEffect) div.getAnimations().get(0).effect();
            effect.keyframes(List.of(Keyframe.of().set("left", "200px")));
            rule.deleteRule("100%");
            rule.appendRule("to { left: 300px }");
            frame(0);
            List<Keyframe> frames = effect.keyframes();
            Keyframe last = frames.get(frames.size() - 1);
            assertNull(last.offset());
            assertEquals(1, last.computedOffset(), 0);
            assertEquals(CgEasings.LINEAR, last.easing());
            assertNull(last.composite());
            assertEquals("200px", last.text().get("left"));
        });
        css("KeyframeEffect.setKeyframes() causes subsequent changes to animation-timing-function to be ignored", () -> {
            UIElement div = addDiv("animation", "anim-simple 100s");
            KeyframeEffect effect = (KeyframeEffect) div.getAnimations().get(0).effect();
            CgEasing ease = Keyframe.of().easing("ease").easing();
            assertEquals(ease, effect.keyframes().get(0).easing());
            effect.keyframes(List.of(Keyframe.of().set("left", "200px"), Keyframe.of().set("left", "300px")));
            assertEquals(CgEasings.LINEAR, effect.keyframes().get(0).easing());
            style(div, "animation-timing-function", "ease-in");
            frame(0);
            assertEquals(CgEasings.LINEAR, effect.keyframes().get(0).easing());
        });
        css("KeyframeEffect.setKeyframes() should NOT cause subsequent changes to @keyframes rules to be ignored if it threw", () -> {
            sheet.insertKeyframes("@keyframes anim-custom { to { left: 100px } }");
            KeyframesRule rule = sheet.keyframesRule("anim-custom");
            UIElement div = addDiv("animation", "anim-custom 100s");
            KeyframeEffect effect = (KeyframeEffect) div.getAnimations().get(0).effect();
            try {
                effect.keyframes(List.of(Keyframe.of().set("left", "200px").offset(2.0)));
                throw new AssertionError("an offset past 1 did not throw");
            } catch (IllegalArgumentException expected) {
            }
            rule.deleteRule("100%");
            rule.appendRule("to { left: 300px }");
            frame(0);
            List<Keyframe> frames = effect.keyframes();
            Keyframe last = frames.get(frames.size() - 1);
            assertEquals(1, last.computedOffset(), 0);
            assertEquals("300px", last.text().get("left"));
        });
    }
}
