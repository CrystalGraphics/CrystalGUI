package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class CancelInterface extends WaapiPage {

    CancelInterface() {
        super("web-animations/interfaces/Animation/cancel.html");
        test("Animated style is cleared after calling Animation.cancel()", () -> {
            UIElement div = createDiv();
            Animation animation = animate(div, EffectTiming.of(100 * SEC), Keyframe.at(0).set("opacity", "0.5"),
                    Keyframe.at(1).set("opacity", "0.5"));
            ready(animation);
            assertEquals("0.5", css(div, "opacity"));
            animation.cancel();
            assertEquals("null", css(div, "opacity"));
        });
        test("After cancelling an animation, it can still be seeked", () -> {
            UIElement div = createDiv();
            Animation animation = margin(div);
            animation.effect().updateTiming(animation.effect().timing().easing("linear"));
            animation.cancel();
            assertEquals("null", css(div, "margin-left"));
            animation.currentTime(50 * SEC);
            assertEquals("150.0px", css(div, "margin-left"));
        });
        test("After cancelling an animation, it can still be re-used", () -> {
            UIElement div = createDiv();
            Animation animation = margin(div);
            ready(animation);
            animation.cancel();
            assertEquals("null", css(div, "margin-left"));
            animation.play();
            assertEquals("100.0px", css(div, "margin-left"));
            ready(animation);
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        leaveOut("Animation.finished promise should not be rejected by cancel method once it is resolved with inside finish method");
    }

    private Animation margin(UIElement div) {
        return animate(div, EffectTiming.of(100 * SEC), Keyframe.at(0).set("margin-left", "100px"),
                Keyframe.at(1).set("margin-left", "200px"));
    }

    /** {@code getComputedStyle}: the computed value, written out; "null" where nothing sets it. */
    private String css(UIElement element, String property) {
        frame(0);
        return String.valueOf((Object) element.getStyle().getComputed(StylePropertyRegistry.byName(property)));
    }
}
