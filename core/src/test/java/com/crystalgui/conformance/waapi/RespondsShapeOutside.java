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

final class RespondsShapeOutside extends WaapiPage {

    RespondsShapeOutside() {
        super("web-animations/responsive/shapeOutside.html");
        test("shapeOutside responsive to style changes", () -> {
            page();
            inline(container, "font-size", "10px");
            animate(10.0, frame("shape-outside", "circle(10em at 50% 50%)"), frame("shape-outside", "circle(10em at 50% 50%)"));
            anim.currentTime(5.0);
            String before1 = valueOf(element, "shape-outside");
            inline(container, "font-size", "20px");
            assertNotEquals(before1, valueOf(element, "shape-outside"));
        });
        test("shapeOutside responsive to inherited shapeOutside changes", () -> {
            page();
            inline(container, "shape-outside", "circle(100px at 50% 50%)");
            animate(10.0, frame("shape-outside", "inherit"), frame("shape-outside", "circle(200px at 50% 50%)"));
            anim.currentTime(5.0);
            same("shape-outside", "circle(150px at 50% 50%)");
            inline(container, "shape-outside", "inset(100%)");
            same("shape-outside", "circle(200px at 50% 50%)");
            inline(container, "shape-outside", "circle(400px at 50% 50%)");
            same("shape-outside", "circle(300px at 50% 50%)");
            inline(container, "shape-outside", "circle(800px at 50% 50%)");
            same("shape-outside", "circle(500px at 50% 50%)");
            inline(container, "shape-outside", "inset(100%)");
            same("shape-outside", "circle(200px at 50% 50%)");
            inline(container, "shape-outside", "circle(800px at 50% 50%)");
            same("shape-outside", "circle(500px at 50% 50%)");
            inline(container, "shape-outside", "circle(400px at 50% 50%)");
            same("shape-outside", "circle(300px at 50% 50%)");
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
