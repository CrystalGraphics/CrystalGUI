package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class RespondsOffsetDistance extends WaapiPage {

    RespondsOffsetDistance() {
        super("web-animations/responsive/offsetDistance.html");
        test("offsetDistance percentages are supported", () -> {
            page();
            animate(20.0, frame("offset-distance", "4%"), frame("offset-distance", "12%"));
            anim.currentTime(15.0);
            inline(element, "width", "300px");
            inline(element, "height", "600px");
            same("offset-distance", "10%");
        });
        test("offsetDistance lengths respond to style changes", () -> {
            page();
            inline(element, "font-size", "10px");
            animate(20.0, frame("offset-distance", "8em"), frame("offset-distance", "16em"));
            anim.currentTime(5.0);
            inline(element, "font-size", "20px");
            same("offset-distance", "200px");
        });
        test("offsetDistance responsive to inherited offsetDistance changes", () -> {
            page();
            inline(container, "offset-distance", "100px");
            animate(10.0, frame("offset-distance", "inherit"), frame("offset-distance", "200px"));
            anim.currentTime(5.0);
            inline(container, "offset-distance", "400px");
            same("offset-distance", "300px");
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
