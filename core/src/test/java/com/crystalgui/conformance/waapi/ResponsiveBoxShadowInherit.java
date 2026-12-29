package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class ResponsiveBoxShadowInherit extends WaapiPage {

    ResponsiveBoxShadowInherit() {
        super("web-animations/responsive/box-shadow-responsive.html");
        test("Animating to inherit responsive to change in style", () -> {
            page("green 20px 20px 20px 20px", "inherit");
            inline(container, "box-shadow", "blue 0px 0px 0px 0px");
            at(0.25, "rgb(0, 96, 64) 15px 15px 15px 15px");
            at(0.75, "rgb(0, 32, 191) 5px 5px 5px 5px");
            inline(container, "box-shadow", "yellow 100px 100px 100px 100px");
            at(0.25, "rgb(64, 160, 0) 40px 40px 40px 40px");
            at(0.75, "rgb(191, 223, 0) 80px 80px 80px 80px");
        });
        test("Animating from inherit responsive to change in style", () -> {
            page("inherit", "green 20px 20px 20px 20px");
            inline(container, "box-shadow", "blue 0px 0px 0px 0px, yellow 100px 100px 100px 100px");
            at(0.25, "rgb(0, 32, 191) 5px 5px 5px 5px, rgba(255, 255, 0, 0.75) 75px 75px 75px 75px");
            at(0.75, "rgb(0, 96, 64) 15px 15px 15px 15px, rgba(255, 255, 0, 0.25) 25px 25px 25px 25px");
            inline(container, "box-shadow", "yellow 100px 100px 100px 100px");
            at(0.25, "rgb(191, 223, 0) 80px 80px 80px 80px");
            at(0.75, "rgb(64, 160, 0) 40px 40px 40px 40px");
        });
    }

    private UIElement container, element;
    private Animation anim;

    private void page(String from, String to) {
        container = createDiv();
        element = new UIElement();
        container.append(element);
        anim = element.animate(Keyframe.indexed().values("box-shadow", from, to).build(), EffectTiming.of(1000));
        anim.pause();
    }

    private void at(double progress, String css) {
        anim.currentTime(progress * 1000);
        UIElement reference = createDiv();
        inline(reference, "box-shadow", css);
        frame(0);
        assertEquals("at " + progress, computed(reference, "box-shadow"), computed(element, "box-shadow"));
    }
}
