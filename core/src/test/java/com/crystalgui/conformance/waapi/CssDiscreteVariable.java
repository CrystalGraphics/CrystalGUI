package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/unregistered-custom-property-transition.html}. */
final class CssDiscreteVariable extends CssPage {

    CssDiscreteVariable() {
        super("css/css-transitions/unregistered-custom-property-transition.html",
                ".target1 { transition: --x 1s step-start; transition-behavior: allow-discrete } .target2 { transition: --x 1s step-start; transition-behavior: allow-discrete; --x: a } .target3 { transition: --y 1s step-start; transition-behavior: allow-discrete; --y: a }");
        css("unset -> first value transition with allow-discrete", () -> {
            UIElement div = addDiv();
            div.addClass("target1");
            List<String> said = transitions(div);
            styleOf(div, "color");
            assertEquals(null, div.getStyle().environment().get("--x"));
            style(div, "--x", "a");
            Animation anim = div.getAnimations().get(0);
            frame(16);
            frame(16);
            assertEquals(1, said.stream().filter(each -> each.startsWith("START")).count());
            anim.finish();
            finished(anim);
            styleOf(div, "color");
            assertEquals("a", div.getStyle().environment().get("--x"));
        });
        css("first value -> unset transition with allow-discrete", () -> {
            UIElement div = addDiv();
            div.addClass("target2");
            List<String> said = transitions(div);
            styleOf(div, "color");
            assertEquals("a", div.getStyle().environment().get("--x"));
            style(div, "--x", "unset");
            Animation anim = div.getAnimations().get(0);
            frame(16);
            frame(16);
            assertEquals(1, said.stream().filter(each -> each.startsWith("START")).count());
            anim.finish();
            finished(anim);
            styleOf(div, "color");
            assertEquals(null, div.getStyle().environment().get("--x"));
        });
        css("retargeting a running transition with allow-discrete", () -> {
            UIElement div = addDiv();
            div.addClass("target3");
            List<String> said = transitions(div);
            styleOf(div, "color");
            style(div, "--y", "b");
            Animation first = div.getAnimations().get(0);
            frame(16);
            frame(16);
            assertEquals(1, said.stream().filter(each -> each.startsWith("START")).count());
            style(div, "--y", "c");
            first.finish();
            frame(16);
            Animation second = div.getAnimations().get(0);
            frame(16);
            frame(16);
            assertEquals(2, said.stream().filter(each -> each.startsWith("START")).count());
            second.finish();
            finished(second);
            styleOf(div, "color");
            assertEquals("c", div.getStyle().environment().get("--y"));
        });
    }
}
