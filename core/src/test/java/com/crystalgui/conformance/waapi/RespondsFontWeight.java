package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class RespondsFontWeight extends WaapiPage {

    RespondsFontWeight() {
        super("web-animations/responsive/fontWeight.html");
        test("Relative font weight bolder responsive to style changes", () -> {
            page();
            inline(container, "font-weight", "100");
            animate(10.0, frame("font-weight", "bolder"), frame("font-weight", "bolder"));
            anim.currentTime(5.0);
            String before1 = valueOf(element, "font-weight");
            inline(container, "font-weight", "800");
            assertNotEquals(before1, valueOf(element, "font-weight"));
        });
        test("Relative font weight lighter responsive to style changes", () -> {
            page();
            inline(container, "font-weight", "900");
            animate(10.0, frame("font-weight", "lighter"), frame("font-weight", "lighter"));
            anim.currentTime(5.0);
            String before1 = valueOf(element, "font-weight");
            inline(container, "font-weight", "200");
            assertNotEquals(before1, valueOf(element, "font-weight"));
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
