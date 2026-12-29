package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class RespondsOffsetRotate extends WaapiPage {

    RespondsOffsetRotate() {
        super("web-animations/responsive/offsetRotate.html");
        test("offsetRotate responsive to inherited offsetRotate changes", () -> {
            page();
            inline(container, "offset-rotate", "auto 100deg");
            animate(10.0, frame("offset-rotate", "inherit"), frame("offset-rotate", "auto 200deg"));
            anim.currentTime(5.0);
            same("offset-rotate", "auto 150deg");
            inline(container, "offset-rotate", "400deg");
            same("offset-rotate", "auto 200deg");
            inline(container, "offset-rotate", "400deg auto");
            same("offset-rotate", "auto 300deg");
            inline(container, "offset-rotate", "800deg auto");
            same("offset-rotate", "auto 500deg");
            inline(container, "offset-rotate", "400deg");
            same("offset-rotate", "auto 200deg");
            inline(container, "offset-rotate", "800deg auto");
            same("offset-rotate", "auto 500deg");
            inline(container, "offset-rotate", "400deg auto");
            same("offset-rotate", "auto 300deg");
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
