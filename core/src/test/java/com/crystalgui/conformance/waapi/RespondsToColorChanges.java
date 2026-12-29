package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.paint.StrokeColorList;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.ui.dom.UIElement;

final class RespondsToColorChanges extends WaapiPage {

    RespondsToColorChanges() {
        super("web-animations/responsive/to-color-change.html");
        test("Background color responsive to currentColor changes", () -> {
            UIElement element = createDiv();
            inline(element, "color", "rgb(204, 0, 0)");
            half(element, "background-color", "currentcolor", "rgb(0, 68, 0)");
            inline(element, "color", "rgb(0, 0, 204)");
            assertEquals(rgb(0, 34, 102), colour(element, "background-color"));
        });
        test("Fill color responsive to currentColor changes", () -> {
            UIElement element = createDiv();
            inline(element, "color", "rgb(204, 0, 0)");
            half(element, "fill", "currentcolor", "rgb(0, 68, 0)");
            inline(element, "color", "rgb(0, 0, 204)");
            assertEquals(rgb(0, 34, 102), colour(element, "fill-color"));
        });
        test("Color interpolation uses pre-multiplied colors", () -> {
            UIElement element = createDiv();
            inline(element, "color", "rgb(204, 0, 0)");
            Animation anim = half(element, "background-color", "rgba(250, 240, 220, 0.431372549)", "currentcolor");
            anim.currentTime(3.0);
            inline(element, "color", "rgba(160, 190, 180, 0.980392157)");
            assertEquals("#98ced7c8", colour(element, "background-color"));
        });
        test("Border color responsive to currentColor changes", () -> {
            UIElement element = createDiv();
            inline(element, "color", "rgb(204, 0, 0)");
            Keyframe from = Keyframe.of().offset(0.0), to = Keyframe.of().offset(1.0);
            from.set("border-bottom-color", "currentcolor");
            to.set("border-bottom-color", "rgb(0, 68, 0)");
            from.set("border-left-color", "currentcolor");
            to.set("border-left-color", "rgb(0, 70, 0)");
            from.set("border-right-color", "currentcolor");
            to.set("border-right-color", "rgb(0, 72, 0)");
            from.set("border-top-color", "currentcolor");
            to.set("border-top-color", "rgb(0, 74, 0)");
            Animation anim = element.animate(List.of(from, to), EffectTiming.of(10));
            anim.pause();
            anim.currentTime(5.0);
            inline(element, "color", "rgb(0, 0, 204)");
            assertEquals(rgb(0, 34, 102), colour(element, "border-bottom-color"));
            assertEquals(rgb(0, 35, 102), colour(element, "border-left-color"));
            assertEquals(rgb(0, 36, 102), colour(element, "border-right-color"));
            assertEquals(rgb(0, 37, 102), colour(element, "border-top-color"));
        });
        test("Border color responsive to currentColor changes again", () -> {
            UIElement element = createDiv();
            inline(element, "color", "rgb(204, 0, 0)");
            Keyframe from = Keyframe.of().offset(0.0), to = Keyframe.of().offset(1.0);
            from.set("border-bottom-color", "currentcolor");
            to.set("border-bottom-color", "rgb(0, 68, 0)");
            from.set("border-left-color", "currentcolor");
            to.set("border-left-color", "rgb(0, 70, 0)");
            from.set("border-right-color", "currentcolor");
            to.set("border-right-color", "rgb(0, 72, 0)");
            from.set("border-top-color", "currentcolor");
            to.set("border-top-color", "rgb(0, 74, 0)");
            Animation anim = element.animate(List.of(from, to), EffectTiming.of(10));
            anim.pause();
            anim.currentTime(5.0);
            inline(element, "color", "rgb(0, 0, 200)");
            assertEquals(rgb(0, 34, 100), colour(element, "border-bottom-color"));
            assertEquals(rgb(0, 35, 100), colour(element, "border-left-color"));
            assertEquals(rgb(0, 36, 100), colour(element, "border-right-color"));
            assertEquals(rgb(0, 37, 100), colour(element, "border-top-color"));
        });
        test("Outline color responsive to currentColor changes", () -> {
            UIElement element = createDiv();
            inline(element, "color", "rgb(204, 0, 0)");
            half(element, "outline-color", "currentcolor", "rgb(0, 68, 0)");
            inline(element, "color", "rgb(0, 0, 204)");
            assertEquals(rgb(0, 34, 102), colour(element, "outline-color"));
        });
        test("Stroke color responsive to currentColor changes", () -> {
            UIElement element = createDiv();
            inline(element, "color", "rgb(204, 0, 0)");
            half(element, "stroke", "rgb(0, 68, 0)", "currentcolor");
            inline(element, "color", "rgb(0, 0, 204)");
            frame(0);
            StyleColor stroke = (StyleColor) ((StrokeColorList) (Object) element.computedStyle().get(StylePropertyRegistry.byName("stroke-color"))).colors().get(0);
            assertEquals(rgb(0, 34, 102), String.format("#%08x", stroke.resolve(element.computedStyle().get(StylePropertyRegistry.COLOR))));
        });
        test("Text decoration color responsive to currentColor changes", () -> {
            UIElement element = createDiv();
            inline(element, "color", "rgb(204, 0, 0)");
            half(element, "text-decoration-color", "rgb(0, 68, 0)", "currentcolor");
            inline(element, "color", "rgb(0, 0, 204)");
            assertEquals(rgb(0, 34, 102), colour(element, "text-decoration-color"));
        });
        test("Color responsive to parent currentColor changes", () -> {
            UIElement container = createDiv(), child = createDiv();
            container.append(child);
            inline(child, "color", "rgb(10, 10, 10)");
            inline(container, "color", "rgb(204, 0, 0)");
            Animation anim = half(child, "color", "currentcolor", "rgb(0, 68, 0)");
            inline(container, "color", "rgb(0, 0, 204)");
            assertEquals(rgb(0, 34, 102), colour(child, "color"));
            anim.currentTime(7.5);
            inline(container, "color", "rgb(136, 0, 136)");
            assertEquals(rgb(34, 51, 34), colour(child, "color"));
        });
        test("Color responsive to repeated parent currentColor changes", () -> {
            UIElement container = createDiv(), child = createDiv();
            container.append(child);
            inline(child, "color", "rgb(10, 10, 10)");
            inline(container, "color", "rgb(204, 0, 0)");
            Animation anim = half(child, "color", "rgb(0, 68, 0)", "currentcolor");
            inline(container, "color", "rgb(0, 0, 204)");
            assertEquals(rgb(0, 34, 102), colour(child, "color"));
            anim.currentTime(7.5);
            inline(container, "color", "rgb(136, 0, 68)");
            assertEquals(rgb(102, 17, 51), colour(child, "color"));
        });
        test("Color animations respond to inherited changes", () -> {
            UIElement container = createDiv(), child = createDiv();
            container.append(child);
            inline(container, "column-rule-color", "rgb(170, 70, 70)");
            half(child, "column-rule-color", "inherit", "rgb(70, 70, 170)");
            frame(0);
            assertStyle(child, "column-rule-color", "rgb(120, 70, 120)");
            inline(container, "column-rule-color", "rgb(70, 170, 70)");
            frame(0);
            assertStyle(child, "column-rule-color", "rgb(70, 120, 120)");
        });
        leaveOut("Color animations do not expose visited status", "nothing here is a visited link");
        leaveOut("Color animations do not expose parent visited status", "nothing here is a visited link");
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
