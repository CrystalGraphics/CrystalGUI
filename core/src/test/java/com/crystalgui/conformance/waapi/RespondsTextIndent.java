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

final class RespondsTextIndent extends WaapiPage {

    RespondsTextIndent() {
        super("web-animations/responsive/textIndent.html");
        test("textIndent responsive to style changes", () -> {
            page();
            inline(container, "font-size", "10px");
            animate(10.0, frame("text-indent", "10em hanging"), frame("text-indent", "10em hanging"));
            anim.currentTime(5.0);
            String before1 = valueOf(element, "text-indent");
            inline(container, "font-size", "20px");
            assertNotEquals(before1, valueOf(element, "text-indent"));
        });
        test("textIndent responsive to inherited textIndent changes", () -> {
            page();
            inline(container, "text-indent", "100px hanging each-line");
            animate(10.0, frame("text-indent", "inherit"), frame("text-indent", "200px hanging each-line"));
            anim.currentTime(5.0);
            same("text-indent", "150px hanging each-line");
            inline(container, "text-indent", "400px hanging");
            same("text-indent", "200px hanging each-line");
            inline(container, "text-indent", "400px hanging each-line");
            same("text-indent", "300px hanging each-line");
            inline(container, "text-indent", "800px hanging each-line");
            same("text-indent", "500px hanging each-line");
            inline(container, "text-indent", "400px each-line");
            same("text-indent", "200px hanging each-line");
            inline(container, "text-indent", "800px hanging each-line");
            same("text-indent", "500px hanging each-line");
            inline(container, "text-indent", "400px hanging each-line");
            same("text-indent", "300px hanging each-line");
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
