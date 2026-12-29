package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.Locale;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class TransformedDistance extends WaapiPage {

    TransformedDistance() {
        super("web-animations/animation-model/keyframe-effects/effect-value-transformed-distance.html");
        test("A step-start function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "step-start"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("step-start").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A steps(1, start) function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "steps(1, start)"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("steps(1, start)").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A steps(2, start) function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "steps(2, start)"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("steps(2, start)").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A step-end function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "step-end"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("step-end").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A steps(1) function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "steps(1)"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("steps(1)").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A steps(1, end) function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "steps(1, end)"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("steps(1, end)").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A steps(2, end) function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "steps(2, end)"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("steps(2, end)").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A linear function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "linear"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("linear").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A ease function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "ease"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("ease").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A ease-in function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "ease-in"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("ease-in").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A ease-in-out function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "ease-in-out"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("ease-in-out").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A ease-out function on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "ease-out"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("ease-out").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A easing function which produces values greater than 1 on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "cubic-bezier(0, 1.5, 1, 1.5)"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("cubic-bezier(0, 1.5, 1, 1.5)").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("A easing function which produces values less than 1 on a keyframe affects the resulting style", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, forwards(2000), kf("width", "0px"), kf("width", "100px", "easing", "cubic-bezier(0, -0.5, 1, -0.5)"), kf("width", "200px"));
            CgEasing easing = Keyframe.of().easing("cubic-bezier(0, -0.5, 1, -0.5)").easing();
            for (int time : new int[] { 0, 999, 1000, 1100, 1500, 2000 }) {
                anim.currentTime(time);
                double expected = time < 1000 ? time / 10.0 : 100 + easing.ease((time - 1000) / 1000.0) * 100;
                assertEquals("at " + time, expected, width(div), 0.02);
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a step-start function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("step-start");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a steps(1, start) function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("steps(1, start)");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a steps(2, start) function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("steps(2, start)");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a step-end function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("step-end");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a steps(1) function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("steps(1)");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a steps(1, end) function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("steps(1, end)");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a steps(2, end) function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("steps(2, end)");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a linear function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("linear");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a ease function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("ease");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a ease-in function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("ease-in");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a ease-in-out function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("ease-in-out");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a ease-out function does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("ease-out");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a easing function which produces values greater than 1 does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("cubic-bezier(0, 1.5, 1, 1.5)");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
        test("Linear-equivalent cubic-bezier keyframe easing applied to an effect with a easing function which produces values less than 1 does not alter the result", () -> {
            for (String equivalent : new String[] { "cubic-bezier(0, 0, 0, 0)", "cubic-bezier(1, 1, 1, 1)" }) {
                EffectTiming timing = forwards(1000).easing("cubic-bezier(0, -0.5, 1, -0.5)");
                UIElement linear = createDiv();
                Animation one = play(linear, timing, kf("width", "0px"), kf("width", "100px"));
                UIElement same = createDiv();
                Animation other = play(same, timing, kf("width", "0px", "easing", equivalent), kf("width", "100px"));
                for (int time : new int[] { 0, 250, 500, 750, 1000 }) {
                    one.currentTime(time);
                    other.currentTime(time);
                    assertEquals("at " + time, width(linear), width(same), 1e-3);
                }
            }
        });
    }

    private static Keyframe kf(String... pairs) {
        Keyframe out = Keyframe.of();
        for (int i = 0; i < pairs.length; i += 2) {
            if (pairs[i].equals("easing")) out.easing(pairs[i + 1]);
            else if (pairs[i].equals("offset")) out.offset(Double.parseDouble(pairs[i + 1]));
            else if (pairs[i].equals("composite")) out.composite(Composite.valueOf(pairs[i + 1].toUpperCase(Locale.ROOT)));
            else out.set(pairs[i], pairs[i + 1]);
        }
        return out;
    }

    private static Animation play(UIElement element, EffectTiming timing, Keyframe... keyframes) {
        return element.animate(List.of(keyframes), timing);
    }

    private static KeyframeEffect effect(Animation animation) {
        return (KeyframeEffect) animation.effect();
    }

    private static EffectTiming forwards(double ms) {
        return EffectTiming.of(ms).fill(EffectTiming.Fill.FORWARDS);
    }

    private double opacity(UIElement element) {
        frame(0);
        return element.computedStyle().get(StylePropertyRegistry.OPACITY);
    }

    private double width(UIElement element) {
        frame(0);
        return element.box().width();
    }
}
