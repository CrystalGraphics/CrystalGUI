package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/KeyframeEffect-target.tentative.html}. */
final class CssTransitionTarget extends CssPage {

    CssTransitionTarget() {
        super("css/css-transitions/KeyframeEffect-target.tentative.html",
                ".init::after { content: ''; width: 0px; height: 0px; transition: all 10s } .init.change::after { width: 100px; height: 100px } .one::after { content: ''; width: 0px; transition: all 10s } .one.change::after { width: 100px }");
        css("Returned CSS transitions have the correct Animation.target", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "left 100s");
            style(div, "left", "100px");
            assertSame(div, ((KeyframeEffect) div.getAnimations().get(0).effect()).target());
        });
        css("effect.target should return the same CSSPseudoElement object each time", () -> {
            UIElement div = addDiv();
            div.addClass("init");
            styleOf(div, "width");
            div.addClass("change");
            styleOf(div, "width");
            List<Animation> all = document.getAnimations();
            assertEquals(2, all.size());
            assertSame(((KeyframeEffect) all.get(0).effect()).target(), ((KeyframeEffect) all.get(1).effect()).target());
        });
        css("effect.target from the script-generated animation should return the same CSSPseudoElement object as that from the CSS generated transition", () -> {
            UIElement div = addDiv();
            div.addClass("one");
            styleOf(div, "width");
            div.addClass("change");
            styleOf(div, "width");
            List<Animation> all = document.getAnimations();
            KeyframeEffect first = (KeyframeEffect) all.get(0).effect();
            KeyframeEffect effect = new KeyframeEffect(first.target(), first.pseudoElement(),
                    Keyframe.indexed().values("background-color", "blue", "red").build(), EffectTiming.of(3000));
            Animation made = new Animation(effect, document.timeline());
            made.play();
            List<Animation> now = document.getAnimations();
            assertEquals(2, now.size());
            assertNotSame(now.get(0), made);
            assertSame(first.target(), effect.target());
            assertSame(first.target(), ((KeyframeEffect) now.get(0).effect()).target());
        });
    }
}
