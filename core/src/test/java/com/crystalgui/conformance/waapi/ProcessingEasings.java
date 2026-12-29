package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.transition.CssTimingFunction;

final class ProcessingEasings extends WaapiPage {

    ProcessingEasings() {
        super("web-animations/interfaces/KeyframeEffect/processing-a-keyframes-argument-002.html");
        test("easing values are parsed correctly when set on a property-indexed keyframe", () -> {
            assertEquals(written(ease("linear")), written(effect(Keyframe.indexed().values("left", "10px", "20px").easings(ease("linear")).build()).keyframes().get(0).easing()));
            assertEquals(written(ease("ease-in-out")), written(effect(Keyframe.indexed().values("left", "10px", "20px").easings(ease("ease-in-out")).build()).keyframes().get(0).easing()));
            assertEquals(written(ease("ease-in-out")), written(effect(Keyframe.indexed().values("left", "10px", "20px").easings(ease("Ease\\2d in-out")).build()).keyframes().get(0).easing()));
            assertEquals(written(ease("ease")), written(effect(Keyframe.indexed().values("left", "10px", "20px").easings(ease("ease /**/")).build()).keyframes().get(0).easing()));
        });
        test("easing values are parsed correctly when using a keyframe sequence", () -> {
            assertEquals(written(ease("linear")), written(effect(List.of(Keyframe.at(0).set("left", "10px").easing("linear"), Keyframe.at(1).set("left", "20px"))).keyframes().get(0).easing()));
            assertEquals(written(ease("ease-in-out")), written(effect(List.of(Keyframe.at(0).set("left", "10px").easing("ease-in-out"), Keyframe.at(1).set("left", "20px"))).keyframes().get(0).easing()));
            assertEquals(written(ease("ease-in-out")), written(effect(List.of(Keyframe.at(0).set("left", "10px").easing("Ease\\2d in-out"), Keyframe.at(1).set("left", "20px"))).keyframes().get(0).easing()));
            assertEquals(written(ease("ease")), written(effect(List.of(Keyframe.at(0).set("left", "10px").easing("ease /**/"), Keyframe.at(1).set("left", "20px"))).keyframes().get(0).easing()));
        });
        test("Invalid easing values are correctly rejected when set on a property-indexed keyframe", () -> {
            for (String bad : List.of("", "7", "test", "initial", "inherit", "unset", "unrecognized", "var(--x)", "ease-in-out, ease-out", "cubic-bezier(1.1, 0, 1, 1)", "cubic-bezier(0, 0, 1.1, 1)", "cubic-bezier(-0.1, 0, 1, 1)", "cubic-bezier(0, 0, -0.1, 1)", "cubic-bezier(0.1, 0, 4, 0.4)", "steps(-1, start)", "steps(0.1, start)", "steps(3, nowhere)", "steps(-3, end)", "function (a){return a}", "function (x){return x}", "function(x, y){return 0.3}")) {
                assertThrows(bad, IllegalArgumentException.class, () -> Keyframe.of().easing(bad));
            }
        });
        test("Invalid easing values are correctly rejected when using a keyframe sequence", () -> {
            for (String bad : List.of("", "7", "test", "initial", "inherit", "unset", "unrecognized", "var(--x)", "ease-in-out, ease-out", "cubic-bezier(1.1, 0, 1, 1)", "cubic-bezier(0, 0, 1.1, 1)", "cubic-bezier(-0.1, 0, 1, 1)", "cubic-bezier(0, 0, -0.1, 1)", "cubic-bezier(0.1, 0, 4, 0.4)", "steps(-1, start)", "steps(0.1, start)", "steps(3, nowhere)", "steps(-3, end)", "function (a){return a}", "function (x){return x}", "function(x, y){return 0.3}")) {
                assertThrows(bad, IllegalArgumentException.class, () -> Keyframe.of().easing(bad));
            }
        });
        leaveOut("Invalid easing values are correctly rejected after doing all the iterating");
        leaveOut("Errors from invalid easings on a property-indexed keyframe are thrown after reading all properties");
        leaveOut("Errors from invalid easings on a keyframe sequence are thrown after reading all properties");
    }

    private static CgEasing ease(String css) {
        return Keyframe.of().easing(css).easing();
    }

    /** The web compares an easing by its text. */
    private static String written(CgEasing easing) {
        return easing instanceof CssTimingFunction css ? css.css() : String.valueOf(easing);
    }

    private KeyframeEffect effect(List<Keyframe> keyframes) {
        return new KeyframeEffect(createDiv(), keyframes, EffectTiming.of(0));
    }

    private static void assertFrame(Keyframe frame, Double offset, double computed, String easing, Composite composite,
                                    String... values) {
        assertEquals(offset, frame.offset());
        assertEquals(computed, frame.computedOffset(), 1e-6);
        assertEquals(written(ease(easing)), written(frame.easing()));
        assertEquals(composite, frame.composite());
        Map<String, String> wanted = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) wanted.put(values[i], values[i + 1]);
        assertEquals(wanted, frame.text());
    }

    private static List<String> described(List<Keyframe> frames) {
        return frames.stream()
                .map(k -> k.offset() + " " + k.computedOffset() + " " + written(k.easing()) + " " + k.composite() + " " + k.text())
                .toList();
    }
}
