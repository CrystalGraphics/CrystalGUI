package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.ScrollbarColor;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class ScrollbarColorInterpolation extends WaapiPage {

    ScrollbarColorInterpolation() {
        super("web-animations/animation-model/animation-types/scrollbar-interpolation.html");
        test("Verify scrollbar-color-interpolation", () -> {
            both("black white", "lime darkgreen", "black", "lime", "white", "darkgreen");
            both("#000 pink", "canvas buttontext", "#000", "canvas", "pink", "buttontext");
            both("rgba(255,255,255,0) rgba(128,128,128,0)", "rgba(255,255,255,1) rgba(128,128,128,1)", "rgba(255,255,255,0)", "rgba(255,255,255,1)", "rgba(128,128,128,0)", "rgba(128,128,128,1)");
            both("transparent transparent", "rgba(255,255,255,1) rgba(128,128,128,1)", "transparent", "rgba(255,255,255,1)", "transparent", "rgba(128,128,128,1)");
        });
    }

    private void both(String from, String to, String thumb, String toThumb, String track, String toTrack) {
        ScrollbarColor pair = (ScrollbarColor) halfway("scrollbar-color", from, to);
        assertEquals(from, halfway("background-color", thumb, toThumb), pair.thumb().literalArgb());
        assertEquals(from, halfway("background-color", track, toTrack), pair.track().literalArgb());
    }

    private Object halfway(String property, String from, String to) {
        UIElement container = createDiv();
        Animation anim = container.animate(Keyframe.indexed().values(property, from, to).build(), EffectTiming.of(1000));
        anim.pause();
        anim.currentTime(500);
        frame(0);
        return container.computedStyle().get(StylePropertyRegistry.byName(property));
    }
}
