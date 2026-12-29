package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.ui.dom.UIElement;

final class RespondsToLengthChanges extends WaapiPage {

    RespondsToLengthChanges() {
        super("web-animations/responsive/assorted-lengths.html");
        test("bottom responsive to style changes", () -> {
            UIElement element = createDiv();
            inline(element, "font-size", "10px");
            half(element, "bottom", "3em", "5em");
            inline(element, "font-size", "20px");
            frame(0);
            assertStyle(element, "bottom", "80px");
        });
        test("height responsive to style changes", () -> {
            UIElement element = createDiv();
            inline(element, "font-size", "10px");
            half(element, "height", "3em", "5em");
            inline(element, "font-size", "20px");
            frame(0);
            assertStyle(element, "height", "80px");
        });
        test("letterSpacing responsive to style changes", () -> {
            UIElement element = createDiv();
            inline(element, "font-size", "10px");
            half(element, "letter-spacing", "3em", "5em");
            inline(element, "font-size", "20px");
            frame(0);
            assertStyle(element, "letter-spacing", "80px");
        });
        test("letterSpacing can be normal", () -> {
            UIElement element = createDiv();
            half(element, "letter-spacing", "normal", "normal");
            frame(0);
            assertStyle(element, "letter-spacing", "normal");
        });
        test("marginRight responsive to style changes", () -> {
            UIElement element = createDiv();
            inline(element, "font-size", "10px");
            half(element, "margin-right", "3em", "5em");
            inline(element, "font-size", "20px");
            frame(0);
            assertStyle(element, "margin-right", "80px");
        });
        test("marginRight allows percentages", () -> {
            UIElement container = createDiv(), element = createDiv();
            container.append(element);
            inline(element, "font-size", "10px");
            inline(container, "width", "300px");
            half(element, "margin-right", "3em", "50%");
            inline(element, "font-size", "20px");
            inline(container, "width", "600px");
            frame(0);
            assertStyle(element, "margin-right", "calc(30px + 25%)");
        });
        test("outlineOffset responsive to style changes", () -> {
            UIElement element = createDiv();
            inline(element, "font-size", "10px");
            half(element, "outline-offset", "3em", "5em");
            inline(element, "outline", "dashed thin");
            inline(element, "font-size", "20px");
            frame(0);
            assertEquals("80.0px", String.valueOf((Object) element.computedStyle().get(StylePropertyRegistry.byName("outline-offset-top"))));
        });
        test("perspective responsive to style changes", () -> {
            UIElement container = createDiv();
            inline(container, "font-size", "10px");
            half(container, "perspective", "3em", "5em");
            inline(container, "font-size", "20px");
            frame(0);
            assertStyle(container, "perspective", "80px");
        });
        test("perspective can be none", () -> {
            UIElement element = createDiv();
            Animation anim = half(element, "perspective", "none", "none");
            anim.currentTime(10.0);
            frame(0);
            assertEquals("0.0", String.valueOf((Object) element.computedStyle().get(StylePropertyRegistry.PERSPECTIVE)));
        });
        test("wordSpacing responsive to style changes", () -> {
            UIElement element = createDiv();
            inline(element, "font-size", "10px");
            half(element, "word-spacing", "3em", "5em");
            inline(element, "font-size", "20px");
            frame(0);
            assertStyle(element, "word-spacing", "80px");
        });
    }

    private Animation half(UIElement element, String property, String from, String to) {
        Animation animation = element.animate(Keyframe.indexed().values(property, from, to).build(), EffectTiming.of(10));
        animation.pause();
        animation.currentTime(5.0);
        return animation;
    }

    /** The colour {@code element} shows, as {@code #aarrggbb}: {@code currentcolor} resolved. */
    @SuppressWarnings("unchecked")
    private String colour(UIElement element, String property) {
        frame(0);
        StyleProperty<?> named = StylePropertyRegistry.byName(property);
        Object value = element.computedStyle().get(named);
        int argb = value instanceof StyleColor ? element.computedStyle().argb((StyleProperty<StyleColor>) named) : (Integer) value;
        return String.format("#%08x", argb);
    }

    private static String rgb(int red, int green, int blue) {
        return String.format("#ff%02x%02x%02x", red, green, blue);
    }
}
