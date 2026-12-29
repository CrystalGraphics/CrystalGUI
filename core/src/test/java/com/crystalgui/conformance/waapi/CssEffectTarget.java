package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/KeyframeEffect-target.tentative.html}. */
final class CssEffectTarget extends CssPage {

    CssEffectTarget() {
        super("css/css-animations/KeyframeEffect-target.tentative.html",
                "@keyframes anim { } ::before { content: '' } ::after { content: '' }");
        css("Returned CSS animations have the correct effect target", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            KeyframeEffect effect = (KeyframeEffect) div.getAnimations().get(0).effect();
            assertSame(div, effect.target());
        });
        css("effect.target should return the same CSSPseudoElement object each time", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".after::after { animation: anim 10s, anim 100s }"));
            UIElement div = addDiv();
            div.addClass("after");
            frame(16);
            List<Animation> animations = document.getAnimations();
            assertEquals(2, animations.size());
            assertSame(((KeyframeEffect) animations.get(0).effect()).target(), ((KeyframeEffect) animations.get(1).effect()).target());
        });
        css("effect.target from the script-generated animation should return the same CSSPseudoElement object as that from the CSS generated animation", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".after::after { animation: anim 10s }"));
            UIElement div = addDiv();
            div.addClass("after");
            frame(16);
            KeyframeEffect made = (KeyframeEffect) document.getAnimations().get(0).effect();
            KeyframeEffect effect = new KeyframeEffect(made.target(), made.pseudoElement(),
                    List.of(Keyframe.of().set("background-color", "blue"), Keyframe.of().set("background-color", "red")),
                    EffectTiming.of(3 * SEC));
            Animation animation = new Animation(effect);
            animation.play();
            List<Animation> animations = document.getAnimations();
            assertEquals(2, animations.size());
            assertNotSame(animation, animations.get(0));
            assertSame(made.target(), effect.target());
            assertSame(((KeyframeEffect) animations.get(0).effect()).target(), effect.target());
        });
    }
}
