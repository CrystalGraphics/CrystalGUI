package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.transition.CssTimingFunction;

final class KeyframeEffectConstructor extends WaapiPage {

    KeyframeEffectConstructor() {
        super("web-animations/interfaces/KeyframeEffect/constructor.html");
        test("A KeyframeEffect can be constructed with a one property two value property-indexed keyframes specification", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px").build()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "20px");
        });
        test("A KeyframeEffect constructed with a one property two value property-indexed keyframes specification roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a one shorthand property two value property-indexed keyframes specification", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("margin", "10px", "10px 20px 30px 40px").build()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin", "10px 20px 30px 40px");
        });
        test("A KeyframeEffect constructed with a one shorthand property two value property-indexed keyframes specification roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("margin", "10px", "10px 20px 30px 40px").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a two property (one shorthand and one of its longhand components) two value property-indexed keyframes specification", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("margin-top", "50px", "60px").values("margin", "10px", "10px 20px 30px 40px").build()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin-top", "50px", "margin", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin-top", "60px", "margin", "10px 20px 30px 40px");
        });
        test("A KeyframeEffect constructed with a two property (one shorthand and one of its longhand components) two value property-indexed keyframes specification roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("margin-top", "50px", "60px").values("margin", "10px", "10px 20px 30px 40px").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a two property (one shorthand and one of its shorthand components) two value property-indexed keyframes specification", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("border", "pink", "2px").values("border-color", "green", "blue").build()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "border", "pink", "border-color", "green");
            assertFrame(got.get(1), null, 1.0, "linear", null, "border", "2px", "border-color", "blue");
        });
        test("A KeyframeEffect constructed with a two property (one shorthand and one of its shorthand components) two value property-indexed keyframes specification roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("border", "pink", "2px").values("border-color", "green", "blue").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a two property two value property-indexed keyframes specification", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px").values("top", "30px", "40px").build()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px", "top", "30px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "20px", "top", "40px");
        });
        test("A KeyframeEffect constructed with a two property two value property-indexed keyframes specification roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px").values("top", "30px", "40px").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a two property property-indexed keyframes specification with different numbers of values", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").values("top", "40px", "50px").build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px", "top", "40px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px", "top", "50px");
        });
        test("A KeyframeEffect constructed with a two property property-indexed keyframes specification with different numbers of values roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").values("top", "40px", "50px").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a one property two value property-indexed keyframes specification that needs to stringify its values", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("opacity", "0", "1").build()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "opacity", "0");
            assertFrame(got.get(1), null, 1.0, "linear", null, "opacity", "1");
        });
        test("A KeyframeEffect constructed with a one property two value property-indexed keyframes specification that needs to stringify its values roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("opacity", "0", "1").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframes specification with a CSS variable reference", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "var(--dist)", "calc(var(--dist) + 100px)").build()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "calc(var(--dist) + 100px)");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframes specification with a CSS variable reference roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "var(--dist)", "calc(var(--dist) + 100px)").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframes specification with a CSS variable reference in a shorthand property", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("margin", "var(--dist)", "calc(var(--dist) + 100px)").build()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin", "calc(var(--dist) + 100px)");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframes specification with a CSS variable reference in a shorthand property roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("margin", "var(--dist)", "calc(var(--dist) + 100px)").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a one property one value property-indexed keyframes specification", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px").build()).keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("A KeyframeEffect constructed with a one property one value property-indexed keyframes specification roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a one property one non-array value property-indexed keyframes specification", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px").build()).keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("A KeyframeEffect constructed with a one property one non-array value property-indexed keyframes specification roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframes specification with a CSS variable as the property", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("--custom", "1", "2").build()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "--custom", "1");
            assertFrame(got.get(1), null, 1.0, "linear", null, "--custom", "2");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframes specification with a CSS variable as the property roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("--custom", "1", "2").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with a single offset", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.5).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.5, 0.5, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.75, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with a single offset roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.5).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of offsets", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.1, (Double) 0.25, (Double) 0.8).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.1, 0.1, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.8, 0.8, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of offsets roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.1, (Double) 0.25, (Double) 0.8).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of offsets that is too short", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of offsets that is too short roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of offsets that is too long", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25, (Double) 0.5, (Double) 0.75, (Double) 1.0).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of offsets that is too long roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25, (Double) 0.5, (Double) 0.75, (Double) 1.0).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an empty array of offsets", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets().build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an empty array of offsets roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets().build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of offsets with an embedded null value", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, null, (Double) 0.5).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of offsets with an embedded null value roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, null, (Double) 0.5).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of offsets with a trailing null value", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25, null).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of offsets with a trailing null value roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25, null).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of offsets with leading and trailing null values", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, (Double) 0.25, null).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of offsets with leading and trailing null values roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, (Double) 0.25, null).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of offsets with adjacent null values", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, null, (Double) 0.5).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of offsets with adjacent null values roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, null, (Double) 0.5).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of offsets with all null values (and too many at that)", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, null, null, null, null).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of offsets with all null values (and too many at that) roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, null, null, null, null).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with a single null offset", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with a single null offset roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of offsets that is not strictly ascending in the unused part of the array", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.2, (Double) 0.8, (Double) 0.6).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.2, 0.2, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.8, 0.8, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of offsets that is not strictly ascending in the unused part of the array roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.2, (Double) 0.8, (Double) 0.6).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe without any specified easing", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe without any specified easing roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with a single easing", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in")).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-in", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with a single easing roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in")).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of easings", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in"), ease("ease-out"), ease("ease-in-out")).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-out", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in-out", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of easings roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in"), ease("ease-out"), ease("ease-in-out")).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of easings that is too short", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in"), ease("ease-out")).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-out", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of easings that is too short roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in"), ease("ease-out")).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with a single-element array of easings", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in")).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-in", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with a single-element array of easings roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in")).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an empty array of easings", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an empty array of easings roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with an array of easings that is too long", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("steps(1)"), ease("steps(2)"), ease("steps(3)"), ease("steps(4)")).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "steps(1)", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "steps(2)", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "steps(3)", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with an array of easings that is too long roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("steps(1)"), ease("steps(2)"), ease("steps(3)"), ease("steps(4)")).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with a single composite operation", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", Composite.ADD, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", Composite.ADD, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with a single composite operation roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with a composite array", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD, Composite.REPLACE, Composite.ACCUMULATE).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", Composite.REPLACE, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", Composite.ACCUMULATE, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with a composite array roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD, Composite.REPLACE, Composite.ACCUMULATE).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with a composite array that is too short", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px", "40px", "50px").composites(Composite.ADD, Composite.REPLACE).build()).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", Composite.REPLACE, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", Composite.ADD, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", Composite.REPLACE, "left", "40px");
            assertFrame(got.get(4), null, 1.0, "linear", Composite.ADD, "left", "50px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with a composite array that is too short roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px", "40px", "50px").composites(Composite.ADD, Composite.REPLACE).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with a composite array that is too long", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px").composites(Composite.ADD, Composite.REPLACE, Composite.ACCUMULATE).build()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", Composite.REPLACE, "left", "20px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with a composite array that is too long roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px").composites(Composite.ADD, Composite.REPLACE, Composite.ACCUMULATE).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a property-indexed keyframe with a single-element composite array", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD).build()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", Composite.ADD, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", Composite.ADD, "left", "30px");
        });
        test("A KeyframeEffect constructed with a property-indexed keyframe with a single-element composite array roundtrips", () -> {
            List<Keyframe> got = effect(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD).build()).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a one property one keyframe sequence", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(1.0).set("left", "10px"))).keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), (Double) 1.0, 1.0, "linear", null, "left", "10px");
        });
        test("A KeyframeEffect constructed with a one property one keyframe sequence roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(1.0).set("left", "10px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a one property two keyframe sequence", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(1.0).set("left", "20px"))).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "20px");
        });
        test("A KeyframeEffect constructed with a one property two keyframe sequence roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(1.0).set("left", "20px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a two property two keyframe sequence", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "30px"),
                    Keyframe.of().offset(1.0).set("left", "20px").set("top", "40px"))).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px", "top", "30px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "20px", "top", "40px");
        });
        test("A KeyframeEffect constructed with a two property two keyframe sequence roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "30px"),
                    Keyframe.of().offset(1.0).set("left", "20px").set("top", "40px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a one shorthand property two keyframe sequence", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("margin", "10px"),
                    Keyframe.of().offset(1.0).set("margin", "20px 30px 40px 50px"))).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "margin", "10px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "margin", "20px 30px 40px 50px");
        });
        test("A KeyframeEffect constructed with a one shorthand property two keyframe sequence roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("margin", "10px"),
                    Keyframe.of().offset(1.0).set("margin", "20px 30px 40px 50px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a two property (a shorthand and one of its component longhands) two keyframe sequence", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("margin", "10px").set("margin-top", "20px"),
                    Keyframe.of().offset(1.0).set("margin-top", "70px").set("margin", "30px 40px 50px 60px"))).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "margin", "10px", "margin-top", "20px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "margin-top", "70px", "margin", "30px 40px 50px 60px");
        });
        test("A KeyframeEffect constructed with a two property (a shorthand and one of its component longhands) two keyframe sequence roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("margin", "10px").set("margin-top", "20px"),
                    Keyframe.of().offset(1.0).set("margin-top", "70px").set("margin", "30px 40px 50px 60px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a two property keyframe sequence where one property is missing from the first keyframe", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(1.0).set("left", "20px").set("top", "30px"))).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "20px", "top", "30px");
        });
        test("A KeyframeEffect constructed with a two property keyframe sequence where one property is missing from the first keyframe roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(1.0).set("left", "20px").set("top", "30px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a two property keyframe sequence where one property is missing from the last keyframe", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "20px"),
                    Keyframe.of().offset(1.0).set("left", "30px"))).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px", "top", "20px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "30px");
        });
        test("A KeyframeEffect constructed with a two property keyframe sequence where one property is missing from the last keyframe roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "20px"),
                    Keyframe.of().offset(1.0).set("left", "30px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a one property two keyframe sequence that needs to stringify its values", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("opacity", "0"),
                    Keyframe.of().offset(1.0).set("opacity", "1"))).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "opacity", "0");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "opacity", "1");
        });
        test("A KeyframeEffect constructed with a one property two keyframe sequence that needs to stringify its values roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("opacity", "0"),
                    Keyframe.of().offset(1.0).set("opacity", "1"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a keyframe sequence with a CSS variable reference", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("left", "var(--dist)"),
                    Keyframe.of().set("left", "calc(var(--dist) + 100px)"))).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "calc(var(--dist) + 100px)");
        });
        test("A KeyframeEffect constructed with a keyframe sequence with a CSS variable reference roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("left", "var(--dist)"),
                    Keyframe.of().set("left", "calc(var(--dist) + 100px)"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a keyframe sequence with a CSS variable reference in a shorthand property", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("margin", "var(--dist)"),
                    Keyframe.of().set("margin", "calc(var(--dist) + 100px)"))).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin", "calc(var(--dist) + 100px)");
        });
        test("A KeyframeEffect constructed with a keyframe sequence with a CSS variable reference in a shorthand property roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("margin", "var(--dist)"),
                    Keyframe.of().set("margin", "calc(var(--dist) + 100px)"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a keyframe sequence with a CSS variable as its property", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("--custom", "a"),
                    Keyframe.of().set("--custom", "b"))).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "--custom", "a");
            assertFrame(got.get(1), null, 1.0, "linear", null, "--custom", "b");
        });
        test("A KeyframeEffect constructed with a keyframe sequence with a CSS variable as its property roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("--custom", "a"),
                    Keyframe.of().set("--custom", "b"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a keyframe sequence with duplicate values for a given interior offset", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.5).set("left", "20px"),
                    Keyframe.of().offset(0.5).set("left", "30px"),
                    Keyframe.of().offset(0.5).set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px"))).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.5, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), (Double) 0.5, 0.5, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
        });
        test("A KeyframeEffect constructed with a keyframe sequence with duplicate values for a given interior offset roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.5).set("left", "20px"),
                    Keyframe.of().offset(0.5).set("left", "30px"),
                    Keyframe.of().offset(0.5).set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a keyframe sequence with duplicate values for offsets 0 and 1", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.0).set("left", "20px"),
                    Keyframe.of().offset(0.0).set("left", "30px"),
                    Keyframe.of().offset(1.0).set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px"),
                    Keyframe.of().offset(1.0).set("left", "60px"))).keyframes();
            assertEquals(6, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.0, 0.0, "linear", null, "left", "30px");
            assertFrame(got.get(3), (Double) 1.0, 1.0, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
            assertFrame(got.get(5), (Double) 1.0, 1.0, "linear", null, "left", "60px");
        });
        test("A KeyframeEffect constructed with a keyframe sequence with duplicate values for offsets 0 and 1 roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.0).set("left", "20px"),
                    Keyframe.of().offset(0.0).set("left", "30px"),
                    Keyframe.of().offset(1.0).set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px"),
                    Keyframe.of().offset(1.0).set("left", "60px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a two property four keyframe sequence", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.0).set("top", "20px"),
                    Keyframe.of().offset(1.0).set("top", "30px"),
                    Keyframe.of().offset(1.0).set("left", "40px"))).keyframes();
            assertEquals(4, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "linear", null, "top", "20px");
            assertFrame(got.get(2), (Double) 1.0, 1.0, "linear", null, "top", "30px");
            assertFrame(got.get(3), (Double) 1.0, 1.0, "linear", null, "left", "40px");
        });
        test("A KeyframeEffect constructed with a two property four keyframe sequence roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.0).set("top", "20px"),
                    Keyframe.of().offset(1.0).set("top", "30px"),
                    Keyframe.of().offset(1.0).set("left", "40px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a single keyframe sequence with omitted offset", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("left", "10px"))).keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("A KeyframeEffect constructed with a single keyframe sequence with omitted offset roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("left", "10px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a single keyframe sequence with null offset", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("left", "10px"))).keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("A KeyframeEffect constructed with a single keyframe sequence with null offset roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("left", "10px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a one property keyframe sequence with some omitted offsets", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.25).set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px"))).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
        });
        test("A KeyframeEffect constructed with a one property keyframe sequence with some omitted offsets roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.25).set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a one property keyframe sequence with some null offsets", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.25).set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px"))).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
        });
        test("A KeyframeEffect constructed with a one property keyframe sequence with some null offsets roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.25).set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a two property keyframe sequence with some omitted offsets", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "20px"),
                    Keyframe.of().offset(0.25).set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().set("left", "50px").set("top", "60px"),
                    Keyframe.of().offset(1.0).set("left", "70px").set("top", "80px"))).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px", "top", "20px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "30px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "40px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "50px", "top", "60px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "70px", "top", "80px");
        });
        test("A KeyframeEffect constructed with a two property keyframe sequence with some omitted offsets roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "20px"),
                    Keyframe.of().offset(0.25).set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().set("left", "50px").set("top", "60px"),
                    Keyframe.of().offset(1.0).set("left", "70px").set("top", "80px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a one property keyframe sequence with all omitted offsets", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("left", "10px"),
                    Keyframe.of().set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().set("left", "50px"))).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "40px");
            assertFrame(got.get(4), null, 1.0, "linear", null, "left", "50px");
        });
        test("A KeyframeEffect constructed with a one property keyframe sequence with all omitted offsets roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().set("left", "10px"),
                    Keyframe.of().set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().set("left", "50px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a keyframe sequence with different easing values, but the same easing value for a given offset", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).easing("ease").set("left", "10px"),
                    Keyframe.of().offset(0.0).easing("ease").set("top", "20px"),
                    Keyframe.of().offset(0.5).easing("linear").set("left", "30px"),
                    Keyframe.of().offset(0.5).easing("linear").set("top", "40px"),
                    Keyframe.of().offset(1.0).easing("step-end").set("left", "50px"),
                    Keyframe.of().offset(1.0).easing("step-end").set("top", "60px"))).keyframes();
            assertEquals(6, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "ease", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "ease", null, "top", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), (Double) 0.5, 0.5, "linear", null, "top", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "steps(1)", null, "left", "50px");
            assertFrame(got.get(5), (Double) 1.0, 1.0, "steps(1)", null, "top", "60px");
        });
        test("A KeyframeEffect constructed with a keyframe sequence with different easing values, but the same easing value for a given offset roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).easing("ease").set("left", "10px"),
                    Keyframe.of().offset(0.0).easing("ease").set("top", "20px"),
                    Keyframe.of().offset(0.5).easing("linear").set("left", "30px"),
                    Keyframe.of().offset(0.5).easing("linear").set("top", "40px"),
                    Keyframe.of().offset(1.0).easing("step-end").set("left", "50px"),
                    Keyframe.of().offset(1.0).easing("step-end").set("top", "60px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("A KeyframeEffect can be constructed with a keyframe sequence with different composite values, but the same composite value for a given offset", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).composite(Composite.REPLACE).set("left", "10px"),
                    Keyframe.of().offset(0.0).composite(Composite.REPLACE).set("top", "20px"),
                    Keyframe.of().offset(0.5).composite(Composite.ADD).set("left", "30px"),
                    Keyframe.of().offset(0.5).composite(Composite.ADD).set("top", "40px"),
                    Keyframe.of().offset(1.0).composite(Composite.REPLACE).set("left", "50px"),
                    Keyframe.of().offset(1.0).composite(Composite.REPLACE).set("top", "60px"))).keyframes();
            assertEquals(6, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", Composite.REPLACE, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "linear", Composite.REPLACE, "top", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", Composite.ADD, "left", "30px");
            assertFrame(got.get(3), (Double) 0.5, 0.5, "linear", Composite.ADD, "top", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", Composite.REPLACE, "left", "50px");
            assertFrame(got.get(5), (Double) 1.0, 1.0, "linear", Composite.REPLACE, "top", "60px");
        });
        test("A KeyframeEffect constructed with a keyframe sequence with different composite values, but the same composite value for a given offset roundtrips", () -> {
            List<Keyframe> got = effect(List.of(Keyframe.of().offset(0.0).composite(Composite.REPLACE).set("left", "10px"),
                    Keyframe.of().offset(0.0).composite(Composite.REPLACE).set("top", "20px"),
                    Keyframe.of().offset(0.5).composite(Composite.ADD).set("left", "30px"),
                    Keyframe.of().offset(0.5).composite(Composite.ADD).set("top", "40px"),
                    Keyframe.of().offset(1.0).composite(Composite.REPLACE).set("left", "50px"),
                    Keyframe.of().offset(1.0).composite(Composite.REPLACE).set("top", "60px"))).keyframes();
            assertEquals(described(got), described(effect(got).keyframes()));
        });
        test("KeyframeEffect constructor throws with keyframes with an out-of-bounded positive offset", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(List.of(Keyframe.of().set("opacity", "0"),
                    Keyframe.of().set("opacity", "0.5").offset(2.0),
                    Keyframe.of().set("opacity", "1"))));
        });
        test("KeyframeEffect constructor throws with keyframes with an out-of-bounded negative offset", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(List.of(Keyframe.of().set("opacity", "0"),
                    Keyframe.of().set("opacity", "0.5").offset(-1.0),
                    Keyframe.of().set("opacity", "1"))));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframes not loosely sorted by offset", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(Keyframe.indexed().values("opacity", "0", "1").offsets((Double) 1.0, (Double) 0.0).build()));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframes not loosely sorted by offset even though not all offsets are specified", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(Keyframe.indexed().values("opacity", "0", "0.5", "1").offsets((Double) 0.5, (Double) 0.0).build()));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframes with offsets out of range", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(Keyframe.indexed().values("opacity", "0", "0.5", "1").offsets((Double) 0.0, (Double) 1.1).build()));
        });
        test("KeyframeEffect constructor throws with keyframes not loosely sorted by offset", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(List.of(Keyframe.of().set("opacity", "0").offset(1.0),
                    Keyframe.of().set("opacity", "1").offset(0.0))));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframes with an invalid easing value", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(Keyframe.indexed().values("opacity", "0", "0.5", "1").easings(ease("inherit")).build()));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframes with an invalid easing value as one of the array values", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(Keyframe.indexed().values("opacity", "0", "0.5", "1").easings(ease("ease-in"), ease("inherit")).build()));
        });
        test("KeyframeEffect constructor throws with property-indexed keyframe with an invalid easing in the unused part of the array of easings", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("steps(1)"), ease("steps(2)"), ease("steps(3)"), ease("invalid")).build()));
        });
        test("KeyframeEffect constructor throws with empty property-indexed keyframe with an invalid easing", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(Keyframe.indexed().easings(ease("invalid")).build()));
        });
        test("KeyframeEffect constructor throws with empty property-indexed keyframe with an invalid easings array", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(Keyframe.indexed().easings(ease("invalid")).build()));
        });
        test("KeyframeEffect constructor throws with a keyframe sequence with an invalid easing value", () -> {
            assertThrows(IllegalArgumentException.class, () -> effect(List.of(Keyframe.of().set("opacity", "0").easing("jumpy"),
                    Keyframe.of().set("opacity", "1"))));
        });
        test("A KeyframeEffect can be constructed with no frames", () -> {
            assertEquals(0, effect(List.of()).keyframes().size());
        });
        test("easing values are parsed correctly when passed to the KeyframeEffect constructor in KeyframeEffectOptions", () -> {
            assertEquals(written(ease("linear")), written(EffectTiming.of(0).easing("linear").easing()));
            assertEquals(written(ease("ease-in-out")), written(EffectTiming.of(0).easing("ease-in-out").easing()));
            assertEquals(written(ease("ease-in-out")), written(EffectTiming.of(0).easing("Ease\\2d in-out").easing()));
            assertEquals(written(ease("ease")), written(EffectTiming.of(0).easing("ease /**/").easing()));
        });
        test("Invalid easing values are correctly rejected when passed to the KeyframeEffect constructor in KeyframeEffectOptions", () -> {
            for (String bad : List.of("", "7", "test", "initial", "inherit", "unset", "unrecognized", "var(--x)", "ease-in-out, ease-out", "cubic-bezier(1.1, 0, 1, 1)", "cubic-bezier(0, 0, 1.1, 1)", "cubic-bezier(-0.1, 0, 1, 1)", "cubic-bezier(0, 0, -0.1, 1)", "cubic-bezier(0.1, 0, 4, 0.4)", "steps(-1, start)", "steps(0.1, start)", "steps(3, nowhere)", "steps(-3, end)", "function (a){return a}", "function (x){return x}", "function(x, y){return 0.3}")) {
                assertThrows(bad, IllegalArgumentException.class, () -> EffectTiming.of(0).easing(bad));
            }
        });
        test("composite values are parsed correctly when passed to the KeyframeEffect constructor in property-indexed keyframes", () -> {
            for (Composite composite : Composite.values()) {
                assertEquals(composite, effect(Keyframe.indexed().values("left", "10px", "20px").composites(composite).build()).keyframes().get(0).composite());
            }
        });
        test("composite values are parsed correctly when passed to the KeyframeEffect constructor in regular keyframes", () -> {
            for (Composite composite : Composite.values()) {
                assertEquals(composite, effect(List.of(Keyframe.at(0).set("left", "10px").composite(composite), Keyframe.at(1).set("left", "20px"))).keyframes().get(0).composite());
            }
        });
        test("composite value is auto if the composite operation specified on the keyframe effect is being used", () -> {
            for (Composite composite : Composite.values()) {
                KeyframeEffect effect = effect(Keyframe.indexed().values("left", "10px", "20px").build());
                effect.composite(composite);
                assertNull(effect.keyframes().get(0).composite());
            }
        });
        test("A KeyframeEffect constructed without any KeyframeEffectOptions object", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), Keyframe.indexed().values("left", "10px", "20px").build(), EffectTiming.auto());
            EffectTiming timing = effect.timing();
            assertEquals(0, timing.delay(), 0);
            assertEquals(0, timing.endDelay(), 0);
            assertEquals(EffectTiming.Fill.AUTO, timing.fill());
            assertEquals(1, timing.iterations(), 0);
            assertEquals(0, timing.iterationStart(), 0);
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(CgEasings.LINEAR, timing.easing());
            assertEquals(Composite.REPLACE, effect.composite());
            assertEquals(Composite.REPLACE, effect.iterationComposite());
        });
        leaveOut("A KeyframeEffect can be constructed with a property-indexed keyframes specification with an invalid value", "a value CSS refuses throws here");
        leaveOut("A KeyframeEffect constructed with a property-indexed keyframes specification with an invalid value roundtrips", "a value CSS refuses throws here");
        leaveOut("A KeyframeEffect can be constructed with a one property two value property-indexed keyframes specification where the first value is invalid", "a value CSS refuses throws here");
        leaveOut("A KeyframeEffect constructed with a one property two value property-indexed keyframes specification where the first value is invalid roundtrips", "a value CSS refuses throws here");
        leaveOut("A KeyframeEffect can be constructed with a one property two value property-indexed keyframes specification where the second value is invalid", "a value CSS refuses throws here");
        leaveOut("A KeyframeEffect constructed with a one property two value property-indexed keyframes specification where the second value is invalid roundtrips", "a value CSS refuses throws here");
        leaveOut("A KeyframeEffect can be constructed with a single keyframe sequence with string offset", "Java's types can't express it");
        leaveOut("A KeyframeEffect constructed with a single keyframe sequence with string offset roundtrips", "Java's types can't express it");
        leaveOut("A KeyframeEffect can be constructed with a single keyframe sequence with a single calc() offset", "Java's types can't express it");
        leaveOut("A KeyframeEffect constructed with a single keyframe sequence with a single calc() offset roundtrips", "Java's types can't express it");
        leaveOut("KeyframeEffect constructor throws with property-indexed keyframes with an invalid composite value", "Java's types can't express it");
        leaveOut("KeyframeEffect constructor throws with property-indexed keyframes with an invalid composite value as one of the array values", "Java's types can't express it");
        leaveOut("KeyframeEffect constructor throws with keyframes with an invalid composite value", "Java's types can't express it");
        leaveOut("A KeyframeEffect constructed with null target", "an effect here always has a target");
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
