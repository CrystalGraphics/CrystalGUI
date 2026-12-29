package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class ResponsiveBackgroundPosition extends WaapiPage {

    ResponsiveBackgroundPosition() {
        super("web-animations/responsive/background-position-responsive.html");
        test("Animating from a neutral keyframe when the underlying style is explicitly set", () -> {
            page("background-position", null, "100px 100px");
            inline(element, "background-position", "20px 60px");
            at(0.25, "40px 70px");
            at(0.75, "80px 90px");
            inline(element, "background-position", "60px 20px");
            at(0.25, "70px 40px");
            at(0.75, "90px 80px");
        });
        test("Animating from a neutral keyframe when the underlying style is inherited from the parent", () -> {
            page("background-position", "inherit", "100px 100px");
            inline(container, "background-position", "20px 60px");
            at(0.25, "40px 70px");
            at(0.75, "80px 90px");
            inline(container, "background-position", "60px 20px");
            at(0.25, "70px 40px");
            at(0.75, "90px 80px");
        });
    }

    private UIElement container, element;
    private Animation anim;
    private String property;

    private void page(String name, String from, String to) {
        property = name;
        container = createDiv();
        element = new UIElement();
        container.append(element);
        List<Keyframe> frames = from == null ? List.of(Keyframe.at(1).set(name, to))
                : List.of(Keyframe.at(0).set(name, from), Keyframe.at(1).set(name, to));
        anim = element.animate(frames, EffectTiming.of(1000));
        anim.pause();
    }

    private void at(double progress, String css) {
        anim.currentTime(progress * 1000);
        UIElement reference = createDiv();
        inline(reference, property, css);
        frame(0);
        for (String axis : new String[] { "-x", "-y" }) {
            assertEquals("at " + progress, computed(reference, property + axis), computed(element, property + axis));
        }
    }
}
