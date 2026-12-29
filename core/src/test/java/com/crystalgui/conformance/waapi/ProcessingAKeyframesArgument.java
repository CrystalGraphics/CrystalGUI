package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.transition.CssTimingFunction;

final class ProcessingAKeyframesArgument extends WaapiPage {

    ProcessingAKeyframesArgument() {
        super("web-animations/interfaces/KeyframeEffect/processing-a-keyframes-argument-001.html");
        test("Equivalent property-indexed and sequenced keyframes: two properties with one value", () -> {
            assertEquals(described(effect(Keyframe.indexed().values("left", "100px").values("opacity", "1").build()).keyframes()),
                    described(effect(List.of(Keyframe.of().set("left", "100px").set("opacity", "1"))).keyframes()));
        });
        test("Equivalent property-indexed and sequenced keyframes: two properties with three values", () -> {
            assertEquals(described(effect(Keyframe.indexed().values("left", "10px", "100px", "150px").values("opacity", "1", "0", "1").build()).keyframes()),
                    described(effect(List.of(Keyframe.of().set("left", "10px").set("opacity", "1"),
                    Keyframe.of().set("left", "100px").set("opacity", "0"),
                    Keyframe.of().set("left", "150px").set("opacity", "1"))).keyframes()));
        });
        test("Equivalent property-indexed and sequenced keyframes: two properties with different numbers of values", () -> {
            assertEquals(described(effect(Keyframe.indexed().values("left", "0px", "100px", "200px").values("opacity", "0", "1").build()).keyframes()),
                    described(effect(List.of(Keyframe.of().set("left", "0px").set("opacity", "0"),
                    Keyframe.of().set("left", "100px"),
                    Keyframe.of().set("left", "200px").set("opacity", "1"))).keyframes()));
        });
        test("Equivalent property-indexed and sequenced keyframes: same easing applied to all keyframes", () -> {
            assertEquals(described(effect(Keyframe.indexed().values("left", "10px", "100px", "150px").values("opacity", "1", "0", "1").easings(ease("ease")).build()).keyframes()),
                    described(effect(List.of(Keyframe.of().set("left", "10px").set("opacity", "1").easing("ease"),
                    Keyframe.of().set("left", "100px").set("opacity", "0").easing("ease"),
                    Keyframe.of().set("left", "150px").set("opacity", "1").easing("ease"))).keyframes()));
        });
        test("Equivalent property-indexed and sequenced keyframes: same composite applied to all keyframes", () -> {
            assertEquals(described(effect(Keyframe.indexed().values("left", "0px", "100px").composites(Composite.ADD).build()).keyframes()),
                    described(effect(List.of(Keyframe.of().set("left", "0px").composite(Composite.ADD),
                    Keyframe.of().set("left", "100px").composite(Composite.ADD))).keyframes()));
        });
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
