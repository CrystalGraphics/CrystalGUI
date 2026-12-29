package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/custom-property-and-allow-discrete.html}. */
final class CssDiscreteCustom extends CssPage {

    CssDiscreteCustom() {
        super("css/css-transitions/custom-property-and-allow-discrete.html",
                ".target { transition: --foo 10s step-end; transition-behavior: allow-discrete; --foo: bar }");
        css("It is possible to transition an unregistered custom property using \"transition-behavior: allows-discrete\"", () -> {
            UIElement div = addDiv();
            div.addClass("target");
            List<String> said = transitions(div);
            styleOf(div, "color");
            assertEquals("bar", div.getStyle().environment().get("--foo"));
            style(div, "--foo", "baz");
            styleOf(div, "color");
            Animation anim = div.getAnimations().get(0);
            List<Keyframe> frames = ((KeyframeEffect) anim.effect()).keyframes();
            assertEquals("bar", frames.get(0).text().get("--foo"));
            assertEquals("baz", frames.get(frames.size() - 1).text().get("--foo"));
            frame(16);
            frame(16);
            assertEquals(1, said.stream().filter(each -> each.startsWith("START")).count());
            styleOf(div, "color");
            assertEquals("bar", div.getStyle().environment().get("--foo"));
            anim.finish();
            finished(anim);
            styleOf(div, "color");
            assertEquals("baz", div.getStyle().environment().get("--foo"));
        });
        css("It is possible to transition an unregistered custom property using \"transition-behavior: allows-discrete\" when setting \"transition-property\" in the style change that yields the transition", () -> {
            UIElement div = addDiv();
            style(div, "--foo", "bar");
            styleOf(div, "color");
            style(div, "transition", "--foo 10s allow-discrete");
            style(div, "--foo", "baz");
            styleOf(div, "color");
            Animation anim = div.getAnimations().get(0);
            List<Keyframe> frames = ((KeyframeEffect) anim.effect()).keyframes();
            assertEquals("bar", frames.get(0).text().get("--foo"));
            assertEquals("baz", frames.get(frames.size() - 1).text().get("--foo"));
        });
    }
}
