package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class RespondsColumnCount extends WaapiPage {

    RespondsColumnCount() {
        super("web-animations/responsive/columnCount.html");
        test("column-count responsive to inherited column-count changes", () -> {
            page();
            inline(container, "column-count", "auto");
            animate(20.0, frame("column-count", "inherit"), frame("column-count", "6"));
            anim.currentTime(5.0);
            same("column-count", "auto");
            inline(container, "column-count", "2");
            same("column-count", "3");
            anim.currentTime(10.0);
            inline(container, "column-count", "8");
            same("column-count", "7");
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
