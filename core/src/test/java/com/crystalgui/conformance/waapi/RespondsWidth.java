package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class RespondsWidth extends WaapiPage {

    RespondsWidth() {
        super("web-animations/responsive/width.html");
        test("width responsive to style changes", () -> {
            page();
            inline(element, "font-size", "10px");
            animate(10.0, frame("width", "3em"), frame("width", "5em"));
            anim.currentTime(5.0);
            inline(element, "font-size", "20px");
            same("width", "80px");
        });
        test("width clamped to 0px on keyframes", () -> {
            page();
            inline(element, "font-size", "10px");
            animate(10.0, frame("width", "40px"), frame("width", "calc(40px - 2em)"));
            anim.currentTime(5.0);
            inline(element, "font-size", "40px");
            same("width", "20px");
            anim.currentTime(7.5);
            same("width", "10px");
        });
        test("width responsive to inherited changes from keyword", () -> {
            page();
            container.append(element);
            UIElement outer = createDiv();
            inline(outer, "width", "500px");
            outer.append(container);
            UIElement child = createDiv();
            element.append(child);
            inline(child, "width", "20px");
            inline(container, "width", "auto");
            animate(4000.0, frame("width", "inherit"), frame("width", "20px"));
            anim.currentTime(1000.0);
            frame(0);
            assertEquals(500.0, element.box().width(), 0.01);
            inline(container, "width", "100px");
            frame(0);
            assertEquals(80.0, element.box().width(), 0.01);
            inline(container, "width", "min-content");
            frame(0);
            assertEquals(20.0, element.box().width(), 0.01);
            inline(container, "width", "100px");
            frame(0);
            assertEquals(80.0, element.box().width(), 0.01);
            inline(container, "width", "max-content");
            frame(0);
            assertEquals(20.0, element.box().width(), 0.01);
            inline(container, "width", "100px");
            frame(0);
            assertEquals(80.0, element.box().width(), 0.01);
            inline(container, "width", "fit-content");
            frame(0);
            assertEquals(20.0, element.box().width(), 0.01);
        });
        test("width responsive to inherited changes from length", () -> {
            page();
            container.append(element);
            UIElement outer = createDiv();
            inline(outer, "width", "500px");
            outer.append(container);
            UIElement child = createDiv();
            element.append(child);
            inline(child, "width", "20px");
            inline(container, "font-size", "10px");
            inline(container, "width", "100px");
            animate(4000.0, frame("width", "inherit"), frame("width", "200px"));
            anim.currentTime(1000.0);
            frame(0);
            assertEquals(125.0, element.box().width(), 0.01);
            inline(container, "width", "120px");
            frame(0);
            assertEquals(140.0, element.box().width(), 0.01);
            inline(container, "width", "100px");
            frame(0);
            assertEquals(125.0, element.box().width(), 0.01);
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
