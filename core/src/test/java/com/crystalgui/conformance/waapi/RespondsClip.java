package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class RespondsClip extends WaapiPage {

    RespondsClip() {
        super("web-animations/responsive/clip.html");
        test("clip responsive to inherited clip changes", () -> {
            page();
            inline(container, "clip", "rect(10px, 20px, 30px, 40px)");
            animate(20.0, frame("clip", "inherit"), frame("clip", "rect(10px, 20px, 30px, 40px)"));
            anim.currentTime(5.0);
            same("clip", "inset(10px calc(100% - 20px) calc(100% - 30px) 40px)");
            inline(container, "clip", "rect(10px, 20px, 430px, 440px)");
            same("clip", "inset(10px calc(100% - 20px) calc(100% - 330px) 340px)");
        });
        test("clip responsive to inherited clip changes from auto", () -> {
            page();
            inline(container, "clip", "auto");
            animate(20.0, frame("clip", "inherit"), frame("clip", "rect(10px, 20px, 30px, auto)"));
            anim.currentTime(5.0);
            same("clip", "auto");
            inline(container, "clip", "rect(410px, 420px, 30px, auto)");
            same("clip", "inset(310px calc(100% - 320px) calc(100% - 30px) 0%)");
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
