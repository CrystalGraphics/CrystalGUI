package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotEquals;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.ui.dom.UIElement;

final class RespondsToFontSizeChanges extends WaapiPage {

    RespondsToFontSizeChanges() {
        super("web-animations/responsive/fontSize.html");
        test("Relative font size larger responsive to style changes", () -> {
            UIElement container = createDiv(), element = createDiv();
            container.append(element);
            inline(container, "font-size", "small");
            half(element, "font-size", "larger", "larger");
            frame(0);
            Object before = element.computedStyle().get(StylePropertyRegistry.FONT_SIZE);
            inline(container, "font-size", "medium");
            frame(0);
            assertNotEquals(before, element.computedStyle().get(StylePropertyRegistry.FONT_SIZE));
        });
        test("Relative font size smaller responsive to style changes", () -> {
            UIElement container = createDiv(), element = createDiv();
            container.append(element);
            inline(container, "font-size", "large");
            half(element, "font-size", "smaller", "smaller");
            frame(0);
            Object before = element.computedStyle().get(StylePropertyRegistry.FONT_SIZE);
            inline(container, "font-size", "medium");
            frame(0);
            assertNotEquals(before, element.computedStyle().get(StylePropertyRegistry.FONT_SIZE));
        });
        leaveOut("Font size medium responsive to style changes", "there is no default font size for each font family");
        leaveOut("Font size initial responsive to style changes", "there is no default font size for each font family");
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
