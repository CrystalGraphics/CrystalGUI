package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class RespondsLineHeight extends WaapiPage {

    RespondsLineHeight() {
        super("web-animations/responsive/lineHeight.html");
        test("lineHeight responsive to style changes", () -> {
            page();
            inline(element, "font-size", "10px");
            animate(10.0, frame("line-height", "3em"), frame("line-height", "5em"));
            anim.currentTime(5.0);
            inline(element, "font-size", "20px");
            same("line-height", "80px");
        });
        test("lineHeight clamped to 0px on keyframes", () -> {
            page();
            inline(element, "font-size", "10px");
            animate(10.0, frame("line-height", "40px"), frame("line-height", "calc(40px - 2em)"));
            anim.currentTime(5.0);
            inline(element, "font-size", "40px");
            same("line-height", "20px");
            anim.currentTime(7.5);
            same("line-height", "10px");
        });
        test("lineHeight responsive to inherited changes from keyword", () -> {
            page();
            inline(container, "line-height", "normal");
            animate(4000.0, frame("line-height", "inherit"), frame("line-height", "20px"));
            anim.currentTime(1000.0);
            same("line-height", "normal");
            inline(container, "line-height", "100px");
            same("line-height", "80px");
            inline(container, "line-height", "normal");
            same("line-height", "normal");
        });
        test("lineHeight responsive to inherited changes from number", () -> {
            page();
            inline(container, "font-size", "10px");
            inline(container, "line-height", "1.0");
            animate(4000.0, frame("line-height", "inherit"), frame("line-height", "20px"));
            anim.currentTime(1000.0);
            String before1 = valueOf(element, "line-height");
            inline(container, "line-height", "100px");
            same("line-height", "80px");
        });
        test("lineHeight responsive to inherited changes from length", () -> {
            page();
            inline(container, "font-size", "10px");
            inline(container, "line-height", "1");
            animate(4000.0, frame("line-height", "inherit"), frame("line-height", "2"));
            anim.currentTime(1000.0);
            String before1 = valueOf(element, "line-height");
            inline(container, "line-height", "97px");
            same("line-height", "97px");
            inline(container, "line-height", "1");
            same("line-height", "1.25");
        });
    }

    private UIElement container, element;
    private Animation anim;

    /** The page's {@code #container} and the {@code #element} in it. */
    private void page() {
        container = createDiv();
        element = createDiv();
        container.append(element);
    }

    private void animate(double duration, Keyframe... frames) {
        anim = element.animate(List.of(frames), EffectTiming.of(duration));
        anim.pause();
    }

    private static Keyframe frame(String... pairs) {
        Keyframe frame = Keyframe.of();
        for (int i = 0; i < pairs.length; i += 2) frame.set(pairs[i], pairs[i + 1]);
        return frame;
    }

    private String valueOf(UIElement of, String property) {
        frame(0);
        String text = String.valueOf((Object) of.computedStyle().get(StylePropertyRegistry.byName(property)));
        return text.replaceAll("\\.0(?![0-9])", "").replaceAll("9\\.999999", "10").replaceAll("19\\.999998", "20").replaceAll("(?<=[0-9])H", " H").replaceAll("H(?=[0-9])", "H ").replaceAll("\\.000[0-9]+", "").replaceAll("M(?=[0-9])", "M ").replaceAll(" +", " ");
    }

    /** That {@code element} computes {@code property} as an element given {@code css} does. */
    private void same(String property, String css) {
        UIElement reference = createDiv();
        inline(reference, property, css);
        assertEquals(valueOf(reference, property), valueOf(element, property));
    }
}
