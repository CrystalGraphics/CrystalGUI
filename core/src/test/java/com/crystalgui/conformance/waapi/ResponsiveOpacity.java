package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class ResponsiveOpacity extends WaapiPage {

    ResponsiveOpacity() {
        super("web-animations/responsive/opacity.html");
        test("fillOpacity responsive to inherited changes", () -> {
            inherits("fill-opacity");
        });
        test("floodOpacity responsive to inherited changes", () -> {
            inherits("flood-opacity");
        });
        test("opacity responsive to inherited changes", () -> {
            inherits("opacity");
        });
        test("shapeImageThreshold responsive to inherited changes", () -> {
            inherits("shape-image-threshold");
        });
        test("stopOpacity responsive to inherited changes", () -> {
            inherits("stop-opacity");
        });
        test("strokeOpacity responsive to inherited changes", () -> {
            inherits("stroke-opacity");
        });
    }

    private void inherits(String property) {
        UIElement container = createDiv();
        UIElement element = new UIElement();
        container.append(element);
        inline(container, property, "1");
        Animation player = element.animate(Keyframe.indexed().values(property, "inherit", "0.5").build(), EffectTiming.of(10));
        player.pause();
        player.currentTime(5);
        number(element, property, 0.75);
        inline(container, property, "0.25");
        number(element, property, 0.375);
        inline(container, property, "-0.5");
        number(element, property, 0.25);
        inline(container, property, "2");
        number(element, property, 0.75);
    }

    private void number(UIElement element, String property, double expected) {
        frame(0);
        frame(0);
        String text = String.valueOf((Object) element.computedStyle().get(StylePropertyRegistry.byName(property)));
        assertEquals(expected, Double.parseDouble(text), 1e-4);
    }
}
