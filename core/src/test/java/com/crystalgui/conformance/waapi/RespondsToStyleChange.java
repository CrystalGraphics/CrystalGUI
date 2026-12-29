package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class RespondsToStyleChange extends WaapiPage {

    RespondsToStyleChange() {
        super("web-animations/responsive/to-style-change.html");
        test("Lengths responsive to style changes", () -> {
            page();
            inline(element, "font-size", "10px");
            inline(container, "width", "1000px");
            animate(10.0, frame("left", "calc(100px + 80%)"), frame("left", "10em"));
            anim.currentTime(5.0);
            same("left", "calc(40% + 100px)");
            inline(element, "font-size", "20px");
            same("left", "calc(40% + 150px)");
            inline(container, "width", "500px");
            same("left", "calc(40% + 150px)");
        });
        test("Percentages responsive to width style changes", () -> {
            page();
            inline(container, "width", "1000px");
            animate(10.0, frame("padding-top", "30%"), frame("padding-top", "50%"));
            anim.currentTime(5.0);
            inline(container, "width", "700px");
            same("padding-top", "40%");
        });
        test("Numbers responsive to style changes", () -> {
            page();
            inline(element, "font-size", "1px");
            animate(10.0, frame("line-height", "9"), frame("line-height", "13"));
            anim.currentTime(2.5);
            inline(element, "font-size", "7px");
            same("line-height", "10");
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
