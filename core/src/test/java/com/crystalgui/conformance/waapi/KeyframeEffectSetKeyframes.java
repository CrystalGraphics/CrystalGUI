package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.transition.CssTimingFunction;
import com.crystalgui.ui.dom.UIElement;

final class KeyframeEffectSetKeyframes extends WaapiPage {

    KeyframeEffectSetKeyframes() {
        super("web-animations/interfaces/KeyframeEffect/setKeyframes.html");
        test("Keyframes can be replaced with a one property two value property-indexed keyframes specification", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "20px");
        });
        test("Keyframes can be replaced with a one shorthand property two value property-indexed keyframes specification", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("margin", "10px", "10px 20px 30px 40px").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin", "10px 20px 30px 40px");
        });
        test("Keyframes can be replaced with a two property (one shorthand and one of its longhand components) two value property-indexed keyframes specification", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("margin-top", "50px", "60px").values("margin", "10px", "10px 20px 30px 40px").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin-top", "50px", "margin", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin-top", "60px", "margin", "10px 20px 30px 40px");
        });
        test("Keyframes can be replaced with a two property (one shorthand and one of its shorthand components) two value property-indexed keyframes specification", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("border", "pink", "2px").values("border-color", "green", "blue").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "border", "pink", "border-color", "green");
            assertFrame(got.get(1), null, 1.0, "linear", null, "border", "2px", "border-color", "blue");
        });
        test("Keyframes can be replaced with a two property two value property-indexed keyframes specification", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px").values("top", "30px", "40px").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px", "top", "30px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "20px", "top", "40px");
        });
        test("Keyframes can be replaced with a two property property-indexed keyframes specification with different numbers of values", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").values("top", "40px", "50px").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px", "top", "40px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px", "top", "50px");
        });
        test("Keyframes can be replaced with a one property two value property-indexed keyframes specification that needs to stringify its values", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("opacity", "0", "1").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "opacity", "0");
            assertFrame(got.get(1), null, 1.0, "linear", null, "opacity", "1");
        });
        test("Keyframes can be replaced with a property-indexed keyframes specification with a CSS variable reference", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "var(--dist)", "calc(var(--dist) + 100px)").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "calc(var(--dist) + 100px)");
        });
        test("Keyframes can be replaced with a property-indexed keyframes specification with a CSS variable reference in a shorthand property", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("margin", "var(--dist)", "calc(var(--dist) + 100px)").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin", "calc(var(--dist) + 100px)");
        });
        test("Keyframes can be replaced with a one property one value property-indexed keyframes specification", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("Keyframes can be replaced with a one property one non-array value property-indexed keyframes specification", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("Keyframes can be replaced with a property-indexed keyframes specification with a CSS variable as the property", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("--custom", "1", "2").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "--custom", "1");
            assertFrame(got.get(1), null, 1.0, "linear", null, "--custom", "2");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with a single offset", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.5).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.5, 0.5, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.75, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of offsets", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.1, (Double) 0.25, (Double) 0.8).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.1, 0.1, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.8, 0.8, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of offsets that is too short", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of offsets that is too long", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25, (Double) 0.5, (Double) 0.75, (Double) 1.0).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an empty array of offsets", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets().build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of offsets with an embedded null value", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, null, (Double) 0.5).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of offsets with a trailing null value", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25, null).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of offsets with leading and trailing null values", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, (Double) 0.25, null).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of offsets with adjacent null values", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, null, (Double) 0.5).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of offsets with all null values (and too many at that)", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, null, null, null, null).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with a single null offset", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of offsets that is not strictly ascending in the unused part of the array", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.2, (Double) 0.8, (Double) 0.6).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.2, 0.2, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.8, 0.8, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe without any specified easing", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with a single easing", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in")).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-in", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of easings", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in"), ease("ease-out"), ease("ease-in-out")).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-out", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in-out", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of easings that is too short", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in"), ease("ease-out")).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-out", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with a single-element array of easings", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in")).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-in", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an empty array of easings", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with an array of easings that is too long", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("steps(1)"), ease("steps(2)"), ease("steps(3)"), ease("steps(4)")).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "steps(1)", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "steps(2)", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "steps(3)", null, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with a single composite operation", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", Composite.ADD, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", Composite.ADD, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with a composite array", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD, Composite.REPLACE, Composite.ACCUMULATE).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", Composite.REPLACE, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", Composite.ACCUMULATE, "left", "30px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with a composite array that is too short", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px", "40px", "50px").composites(Composite.ADD, Composite.REPLACE).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", Composite.REPLACE, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", Composite.ADD, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", Composite.REPLACE, "left", "40px");
            assertFrame(got.get(4), null, 1.0, "linear", Composite.ADD, "left", "50px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with a composite array that is too long", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px").composites(Composite.ADD, Composite.REPLACE, Composite.ACCUMULATE).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", Composite.REPLACE, "left", "20px");
        });
        test("Keyframes can be replaced with a property-indexed keyframe with a single-element composite array", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD).build());
            List<Keyframe> got = effect.keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", Composite.ADD, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", Composite.ADD, "left", "30px");
        });
        test("Keyframes can be replaced with a one property one keyframe sequence", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(1.0).set("left", "10px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), (Double) 1.0, 1.0, "linear", null, "left", "10px");
        });
        test("Keyframes can be replaced with a one property two keyframe sequence", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(1.0).set("left", "20px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "20px");
        });
        test("Keyframes can be replaced with a two property two keyframe sequence", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "30px"),
                    Keyframe.of().offset(1.0).set("left", "20px").set("top", "40px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px", "top", "30px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "20px", "top", "40px");
        });
        test("Keyframes can be replaced with a one shorthand property two keyframe sequence", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("margin", "10px"),
                    Keyframe.of().offset(1.0).set("margin", "20px 30px 40px 50px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "margin", "10px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "margin", "20px 30px 40px 50px");
        });
        test("Keyframes can be replaced with a two property (a shorthand and one of its component longhands) two keyframe sequence", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("margin", "10px").set("margin-top", "20px"),
                    Keyframe.of().offset(1.0).set("margin-top", "70px").set("margin", "30px 40px 50px 60px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "margin", "10px", "margin-top", "20px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "margin-top", "70px", "margin", "30px 40px 50px 60px");
        });
        test("Keyframes can be replaced with a two property keyframe sequence where one property is missing from the first keyframe", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(1.0).set("left", "20px").set("top", "30px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "20px", "top", "30px");
        });
        test("Keyframes can be replaced with a two property keyframe sequence where one property is missing from the last keyframe", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "20px"),
                    Keyframe.of().offset(1.0).set("left", "30px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px", "top", "20px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "30px");
        });
        test("Keyframes can be replaced with a one property two keyframe sequence that needs to stringify its values", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("opacity", "0"),
                    Keyframe.of().offset(1.0).set("opacity", "1")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "opacity", "0");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "opacity", "1");
        });
        test("Keyframes can be replaced with a keyframe sequence with a CSS variable reference", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().set("left", "var(--dist)"),
                    Keyframe.of().set("left", "calc(var(--dist) + 100px)")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "calc(var(--dist) + 100px)");
        });
        test("Keyframes can be replaced with a keyframe sequence with a CSS variable reference in a shorthand property", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().set("margin", "var(--dist)"),
                    Keyframe.of().set("margin", "calc(var(--dist) + 100px)")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin", "calc(var(--dist) + 100px)");
        });
        test("Keyframes can be replaced with a keyframe sequence with a CSS variable as its property", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().set("--custom", "a"),
                    Keyframe.of().set("--custom", "b")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "--custom", "a");
            assertFrame(got.get(1), null, 1.0, "linear", null, "--custom", "b");
        });
        test("Keyframes can be replaced with a keyframe sequence with duplicate values for a given interior offset", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.5).set("left", "20px"),
                    Keyframe.of().offset(0.5).set("left", "30px"),
                    Keyframe.of().offset(0.5).set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.5, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), (Double) 0.5, 0.5, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
        });
        test("Keyframes can be replaced with a keyframe sequence with duplicate values for offsets 0 and 1", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.0).set("left", "20px"),
                    Keyframe.of().offset(0.0).set("left", "30px"),
                    Keyframe.of().offset(1.0).set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px"),
                    Keyframe.of().offset(1.0).set("left", "60px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(6, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.0, 0.0, "linear", null, "left", "30px");
            assertFrame(got.get(3), (Double) 1.0, 1.0, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
            assertFrame(got.get(5), (Double) 1.0, 1.0, "linear", null, "left", "60px");
        });
        test("Keyframes can be replaced with a two property four keyframe sequence", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.0).set("top", "20px"),
                    Keyframe.of().offset(1.0).set("top", "30px"),
                    Keyframe.of().offset(1.0).set("left", "40px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(4, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "linear", null, "top", "20px");
            assertFrame(got.get(2), (Double) 1.0, 1.0, "linear", null, "top", "30px");
            assertFrame(got.get(3), (Double) 1.0, 1.0, "linear", null, "left", "40px");
        });
        test("Keyframes can be replaced with a single keyframe sequence with omitted offset", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().set("left", "10px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("Keyframes can be replaced with a single keyframe sequence with null offset", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().set("left", "10px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("Keyframes can be replaced with a one property keyframe sequence with some omitted offsets", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.25).set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
        });
        test("Keyframes can be replaced with a one property keyframe sequence with some null offsets", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.25).set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
        });
        test("Keyframes can be replaced with a two property keyframe sequence with some omitted offsets", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "20px"),
                    Keyframe.of().offset(0.25).set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().set("left", "50px").set("top", "60px"),
                    Keyframe.of().offset(1.0).set("left", "70px").set("top", "80px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px", "top", "20px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "30px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "40px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "50px", "top", "60px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "70px", "top", "80px");
        });
        test("Keyframes can be replaced with a one property keyframe sequence with all omitted offsets", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().set("left", "10px"),
                    Keyframe.of().set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().set("left", "50px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "40px");
            assertFrame(got.get(4), null, 1.0, "linear", null, "left", "50px");
        });
        test("Keyframes can be replaced with a keyframe sequence with different easing values, but the same easing value for a given offset", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).easing("ease").set("left", "10px"),
                    Keyframe.of().offset(0.0).easing("ease").set("top", "20px"),
                    Keyframe.of().offset(0.5).easing("linear").set("left", "30px"),
                    Keyframe.of().offset(0.5).easing("linear").set("top", "40px"),
                    Keyframe.of().offset(1.0).easing("step-end").set("left", "50px"),
                    Keyframe.of().offset(1.0).easing("step-end").set("top", "60px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(6, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "ease", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "ease", null, "top", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), (Double) 0.5, 0.5, "linear", null, "top", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "steps(1)", null, "left", "50px");
            assertFrame(got.get(5), (Double) 1.0, 1.0, "steps(1)", null, "top", "60px");
        });
        test("Keyframes can be replaced with a keyframe sequence with different composite values, but the same composite value for a given offset", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of(Keyframe.of().offset(0.0).composite(Composite.REPLACE).set("left", "10px"),
                    Keyframe.of().offset(0.0).composite(Composite.REPLACE).set("top", "20px"),
                    Keyframe.of().offset(0.5).composite(Composite.ADD).set("left", "30px"),
                    Keyframe.of().offset(0.5).composite(Composite.ADD).set("top", "40px"),
                    Keyframe.of().offset(1.0).composite(Composite.REPLACE).set("left", "50px"),
                    Keyframe.of().offset(1.0).composite(Composite.REPLACE).set("top", "60px")));
            List<Keyframe> got = effect.keyframes();
            assertEquals(6, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", Composite.REPLACE, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "linear", Composite.REPLACE, "top", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", Composite.ADD, "left", "30px");
            assertFrame(got.get(3), (Double) 0.5, 0.5, "linear", Composite.ADD, "top", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", Composite.REPLACE, "left", "50px");
            assertFrame(got.get(5), (Double) 1.0, 1.0, "linear", Composite.REPLACE, "top", "60px");
        });
        test("KeyframeEffect constructor throws with keyframes with an out-of-bounded positive offset", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(List.of(Keyframe.of().set("opacity", "0"),
                    Keyframe.of().set("opacity", "0.5").offset(2.0),
                    Keyframe.of().set("opacity", "1"))));
        });
        test("KeyframeEffect constructor throws with keyframes with an out-of-bounded negative offset", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(List.of(Keyframe.of().set("opacity", "0"),
                    Keyframe.of().set("opacity", "0.5").offset(-1.0),
                    Keyframe.of().set("opacity", "1"))));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframes not loosely sorted by offset", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(Keyframe.indexed().values("opacity", "0", "1").offsets((Double) 1.0, (Double) 0.0).build()));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframes not loosely sorted by offset even though not all offsets are specified", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(Keyframe.indexed().values("opacity", "0", "0.5", "1").offsets((Double) 0.5, (Double) 0.0).build()));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframes with offsets out of range", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(Keyframe.indexed().values("opacity", "0", "0.5", "1").offsets((Double) 0.0, (Double) 1.1).build()));
        });
        test("KeyframeEffect constructor throws with keyframes not loosely sorted by offset", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(List.of(Keyframe.of().set("opacity", "0").offset(1.0),
                    Keyframe.of().set("opacity", "1").offset(0.0))));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframes with an invalid easing value", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(Keyframe.indexed().values("opacity", "0", "0.5", "1").easings(ease("inherit")).build()));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframes with an invalid easing value as one of the array values", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(Keyframe.indexed().values("opacity", "0", "0.5", "1").easings(ease("ease-in"), ease("inherit")).build()));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframe with an invalid easing in the unused part of the array of easings", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("steps(1)"), ease("steps(2)"), ease("steps(3)"), ease("invalid")).build()));
        });
        test("KeyframeEffect constructor throws with empty property-indexed keyframe with an invalid easing", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(Keyframe.indexed().easings(ease("invalid")).build()));
        });
        test("KeyframeEffect constructor throws with empty property-indexed keyframe with an invalid easings array", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(Keyframe.indexed().easings(ease("invalid")).build()));
        });
        test("KeyframeEffect constructor throws with a keyframe sequence with an invalid easing value", () -> {
            KeyframeEffect effect = effect(List.of());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(List.of(Keyframe.of().set("opacity", "0").easing("jumpy"),
                    Keyframe.of().set("opacity", "1"))));
        });
        test("Keyframes can be replaced with an empty keyframe", () -> {
            KeyframeEffect effect = effect(List.of());
            effect.keyframes(List.of());
            assertEquals(0, effect.keyframes().size());
        });
        test("Changes made via setKeyframes should be immediately visible in style", () -> {
            UIElement target = createDiv();
            frame(0);
            Animation animation = animate(target, EffectTiming.of(1000), Keyframe.at(0).set("margin-left", "100px"), Keyframe.at(1).set("margin-left", "200px"));
            animation.currentTime(500);
            frame(0);
            assertStyle(target, "margin-left", "150px");
            ((KeyframeEffect) animation.effect()).keyframes(Keyframe.indexed().values("margin-left", "200px", "300px").build());
            frame(0);
            assertStyle(target, "margin-left", "250px");
        });
        test("Keyframes are not replaced when a later keyframe in the sequence has an invalid offset", () -> {
            KeyframeEffect effect = effect(Keyframe.indexed().values("left", "100px", "200px").build());
            List<String> before = described(effect.keyframes());
            assertThrows(IllegalArgumentException.class, () -> effect.keyframes(List.of(Keyframe.of().set("opacity", "0"), Keyframe.of().offset(2.0).set("opacity", "1"))));
            assertEquals(before, described(effect.keyframes()));
        });
        leaveOut("Keyframes can be replaced with a property-indexed keyframes specification with an invalid value", "a value CSS refuses throws here");
        leaveOut("Keyframes can be replaced with a one property two value property-indexed keyframes specification where the first value is invalid", "a value CSS refuses throws here");
        leaveOut("Keyframes can be replaced with a one property two value property-indexed keyframes specification where the second value is invalid", "a value CSS refuses throws here");
        leaveOut("Keyframes can be replaced with a single keyframe sequence with string offset", "Java's types can't express it");
        leaveOut("Keyframes can be replaced with a single keyframe sequence with a single calc() offset", "Java's types can't express it");
        leaveOut("KeyframeEffect constructor throws with property-indexed keyframes with an invalid composite value", "Java's types can't express it");
        leaveOut("KeyframeEffect constructor throws with property-indexed keyframes with an invalid composite value as one of the array values", "Java's types can't express it");
        leaveOut("KeyframeEffect constructor throws with keyframes with an invalid composite value", "Java's types can't express it");
        leaveOut("Keyframes are not replaced when a later keyframe in the sequence is not an object");
        leaveOut("Keyframes are not replaced when reading a property of a later keyframe in the sequence throws");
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
