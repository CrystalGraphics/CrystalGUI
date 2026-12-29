package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.CssTimingFunction;
import com.crystalgui.ui.dom.UIElement;

final class AnimatableAnimate extends WaapiPage {

    AnimatableAnimate() {
        super("web-animations/interfaces/Animatable/animate.html");
        test("Element.animate() creates an Animation object", () -> {
            assertNotNull(createDiv().animate(List.of(), EffectTiming.auto()));
        });
        test("Element.animate() creates an Animation object with a KeyframeEffect", () -> {
            assertTrue(createDiv().animate(List.of(), EffectTiming.auto()).effect() instanceof KeyframeEffect);
        });
        test("Element.animate() accepts empty keyframe lists (input: [])", () -> {
            assertNotNull(createDiv().animate(List.of(), 2000));
        });
        test("Element.animate() accepts a one property two value property-indexed keyframes specification", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "20px");
        });
        test("Element.animate() accepts a one shorthand property two value property-indexed keyframes specification", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("margin", "10px", "10px 20px 30px 40px").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin", "10px 20px 30px 40px");
        });
        test("Element.animate() accepts a two property (one shorthand and one of its longhand components) two value property-indexed keyframes specification", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("margin-top", "50px", "60px").values("margin", "10px", "10px 20px 30px 40px").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin-top", "50px", "margin", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin-top", "60px", "margin", "10px 20px 30px 40px");
        });
        test("Element.animate() accepts a two property (one shorthand and one of its shorthand components) two value property-indexed keyframes specification", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("border", "pink", "2px").values("border-color", "green", "blue").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "border", "pink", "border-color", "green");
            assertFrame(got.get(1), null, 1.0, "linear", null, "border", "2px", "border-color", "blue");
        });
        test("Element.animate() accepts a two property two value property-indexed keyframes specification", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px").values("top", "30px", "40px").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px", "top", "30px");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "20px", "top", "40px");
        });
        test("Element.animate() accepts a two property property-indexed keyframes specification with different numbers of values", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").values("top", "40px", "50px").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px", "top", "40px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px", "top", "50px");
        });
        test("Element.animate() accepts a one property two value property-indexed keyframes specification that needs to stringify its values", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("opacity", "0", "1").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "opacity", "0");
            assertFrame(got.get(1), null, 1.0, "linear", null, "opacity", "1");
        });
        test("Element.animate() accepts a property-indexed keyframes specification with a CSS variable reference", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "var(--dist)", "calc(var(--dist) + 100px)").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "calc(var(--dist) + 100px)");
        });
        test("Element.animate() accepts a property-indexed keyframes specification with a CSS variable reference in a shorthand property", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("margin", "var(--dist)", "calc(var(--dist) + 100px)").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin", "calc(var(--dist) + 100px)");
        });
        test("Element.animate() accepts a one property one value property-indexed keyframes specification", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("Element.animate() accepts a one property one non-array value property-indexed keyframes specification", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("Element.animate() accepts a property-indexed keyframes specification with a CSS variable as the property", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("--custom", "1", "2").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "--custom", "1");
            assertFrame(got.get(1), null, 1.0, "linear", null, "--custom", "2");
        });
        test("Element.animate() accepts a property-indexed keyframe with a single offset", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.5).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.5, 0.5, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.75, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of offsets", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.1, (Double) 0.25, (Double) 0.8).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.1, 0.1, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.8, 0.8, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of offsets that is too short", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of offsets that is too long", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25, (Double) 0.5, (Double) 0.75, (Double) 1.0).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an empty array of offsets", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets().build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of offsets with an embedded null value", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, null, (Double) 0.5).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of offsets with a trailing null value", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.25, null).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of offsets with leading and trailing null values", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, (Double) 0.25, null).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of offsets with adjacent null values", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, null, (Double) 0.5).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of offsets with all null values (and too many at that)", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets(null, null, null, null, null).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with a single null offset", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of offsets that is not strictly ascending in the unused part of the array", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").offsets((Double) 0.0, (Double) 0.2, (Double) 0.8, (Double) 0.6).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.2, 0.2, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.8, 0.8, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe without any specified easing", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with a single easing", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in")).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-in", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of easings", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in"), ease("ease-out"), ease("ease-in-out")).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-out", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in-out", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of easings that is too short", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in"), ease("ease-out")).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-out", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with a single-element array of easings", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("ease-in")).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "ease-in", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "ease-in", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "ease-in", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an empty array of easings", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with an array of easings that is too long", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("steps(1)"), ease("steps(2)"), ease("steps(3)"), ease("steps(4)")).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "steps(1)", null, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "steps(2)", null, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "steps(3)", null, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with a single composite operation", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", Composite.ADD, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", Composite.ADD, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with a composite array", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD, Composite.REPLACE, Composite.ACCUMULATE).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", Composite.REPLACE, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", Composite.ACCUMULATE, "left", "30px");
        });
        test("Element.animate() accepts a property-indexed keyframe with a composite array that is too short", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px", "40px", "50px").composites(Composite.ADD, Composite.REPLACE).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", Composite.REPLACE, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", Composite.ADD, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", Composite.REPLACE, "left", "40px");
            assertFrame(got.get(4), null, 1.0, "linear", Composite.ADD, "left", "50px");
        });
        test("Element.animate() accepts a property-indexed keyframe with a composite array that is too long", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px").composites(Composite.ADD, Composite.REPLACE, Composite.ACCUMULATE).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 1.0, "linear", Composite.REPLACE, "left", "20px");
        });
        test("Element.animate() accepts a property-indexed keyframe with a single-element composite array", () -> {
            Animation animation = createDiv().animate(Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD).build(), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(3, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", Composite.ADD, "left", "10px");
            assertFrame(got.get(1), null, 0.5, "linear", Composite.ADD, "left", "20px");
            assertFrame(got.get(2), null, 1.0, "linear", Composite.ADD, "left", "30px");
        });
        test("Element.animate() accepts a one property one keyframe sequence", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(1.0).set("left", "10px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), (Double) 1.0, 1.0, "linear", null, "left", "10px");
        });
        test("Element.animate() accepts a one property two keyframe sequence", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(1.0).set("left", "20px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "20px");
        });
        test("Element.animate() accepts a two property two keyframe sequence", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "30px"),
                    Keyframe.of().offset(1.0).set("left", "20px").set("top", "40px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px", "top", "30px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "20px", "top", "40px");
        });
        test("Element.animate() accepts a one shorthand property two keyframe sequence", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("margin", "10px"),
                    Keyframe.of().offset(1.0).set("margin", "20px 30px 40px 50px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "margin", "10px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "margin", "20px 30px 40px 50px");
        });
        test("Element.animate() accepts a two property (a shorthand and one of its component longhands) two keyframe sequence", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("margin", "10px").set("margin-top", "20px"),
                    Keyframe.of().offset(1.0).set("margin-top", "70px").set("margin", "30px 40px 50px 60px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "margin", "10px", "margin-top", "20px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "margin-top", "70px", "margin", "30px 40px 50px 60px");
        });
        test("Element.animate() accepts a two property keyframe sequence where one property is missing from the first keyframe", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(1.0).set("left", "20px").set("top", "30px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "20px", "top", "30px");
        });
        test("Element.animate() accepts a two property keyframe sequence where one property is missing from the last keyframe", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "20px"),
                    Keyframe.of().offset(1.0).set("left", "30px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px", "top", "20px");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "left", "30px");
        });
        test("Element.animate() accepts a one property two keyframe sequence that needs to stringify its values", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("opacity", "0"),
                    Keyframe.of().offset(1.0).set("opacity", "1")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "opacity", "0");
            assertFrame(got.get(1), (Double) 1.0, 1.0, "linear", null, "opacity", "1");
        });
        test("Element.animate() accepts a keyframe sequence with a CSS variable reference", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().set("left", "var(--dist)"),
                    Keyframe.of().set("left", "calc(var(--dist) + 100px)")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "left", "calc(var(--dist) + 100px)");
        });
        test("Element.animate() accepts a keyframe sequence with a CSS variable reference in a shorthand property", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().set("margin", "var(--dist)"),
                    Keyframe.of().set("margin", "calc(var(--dist) + 100px)")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "margin", "var(--dist)");
            assertFrame(got.get(1), null, 1.0, "linear", null, "margin", "calc(var(--dist) + 100px)");
        });
        test("Element.animate() accepts a keyframe sequence with a CSS variable as its property", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().set("--custom", "a"),
                    Keyframe.of().set("--custom", "b")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(2, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "--custom", "a");
            assertFrame(got.get(1), null, 1.0, "linear", null, "--custom", "b");
        });
        test("Element.animate() accepts a keyframe sequence with duplicate values for a given interior offset", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.5).set("left", "20px"),
                    Keyframe.of().offset(0.5).set("left", "30px"),
                    Keyframe.of().offset(0.5).set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.5, 0.5, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), (Double) 0.5, 0.5, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
        });
        test("Element.animate() accepts a keyframe sequence with duplicate values for offsets 0 and 1", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.0).set("left", "20px"),
                    Keyframe.of().offset(0.0).set("left", "30px"),
                    Keyframe.of().offset(1.0).set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px"),
                    Keyframe.of().offset(1.0).set("left", "60px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(6, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "linear", null, "left", "20px");
            assertFrame(got.get(2), (Double) 0.0, 0.0, "linear", null, "left", "30px");
            assertFrame(got.get(3), (Double) 1.0, 1.0, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
            assertFrame(got.get(5), (Double) 1.0, 1.0, "linear", null, "left", "60px");
        });
        test("Element.animate() accepts a two property four keyframe sequence", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.0).set("top", "20px"),
                    Keyframe.of().offset(1.0).set("top", "30px"),
                    Keyframe.of().offset(1.0).set("left", "40px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(4, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "linear", null, "top", "20px");
            assertFrame(got.get(2), (Double) 1.0, 1.0, "linear", null, "top", "30px");
            assertFrame(got.get(3), (Double) 1.0, 1.0, "linear", null, "left", "40px");
        });
        test("Element.animate() accepts a single keyframe sequence with omitted offset", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().set("left", "10px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("Element.animate() accepts a single keyframe sequence with null offset", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().set("left", "10px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(1, got.size());
            assertFrame(got.get(0), null, 1.0, "linear", null, "left", "10px");
        });
        test("Element.animate() accepts a one property keyframe sequence with some omitted offsets", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.25).set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
        });
        test("Element.animate() accepts a one property keyframe sequence with some null offsets", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("left", "10px"),
                    Keyframe.of().offset(0.25).set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().offset(1.0).set("left", "50px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "50px");
        });
        test("Element.animate() accepts a two property keyframe sequence with some omitted offsets", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).set("left", "10px").set("top", "20px"),
                    Keyframe.of().offset(0.25).set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().set("left", "50px").set("top", "60px"),
                    Keyframe.of().offset(1.0).set("left", "70px").set("top", "80px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", null, "left", "10px", "top", "20px");
            assertFrame(got.get(1), (Double) 0.25, 0.25, "linear", null, "left", "30px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "40px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "50px", "top", "60px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", null, "left", "70px", "top", "80px");
        });
        test("Element.animate() accepts a one property keyframe sequence with all omitted offsets", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().set("left", "10px"),
                    Keyframe.of().set("left", "20px"),
                    Keyframe.of().set("left", "30px"),
                    Keyframe.of().set("left", "40px"),
                    Keyframe.of().set("left", "50px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(5, got.size());
            assertFrame(got.get(0), null, 0.0, "linear", null, "left", "10px");
            assertFrame(got.get(1), null, 0.25, "linear", null, "left", "20px");
            assertFrame(got.get(2), null, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), null, 0.75, "linear", null, "left", "40px");
            assertFrame(got.get(4), null, 1.0, "linear", null, "left", "50px");
        });
        test("Element.animate() accepts a keyframe sequence with different easing values, but the same easing value for a given offset", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).easing("ease").set("left", "10px"),
                    Keyframe.of().offset(0.0).easing("ease").set("top", "20px"),
                    Keyframe.of().offset(0.5).easing("linear").set("left", "30px"),
                    Keyframe.of().offset(0.5).easing("linear").set("top", "40px"),
                    Keyframe.of().offset(1.0).easing("step-end").set("left", "50px"),
                    Keyframe.of().offset(1.0).easing("step-end").set("top", "60px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(6, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "ease", null, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "ease", null, "top", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", null, "left", "30px");
            assertFrame(got.get(3), (Double) 0.5, 0.5, "linear", null, "top", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "steps(1)", null, "left", "50px");
            assertFrame(got.get(5), (Double) 1.0, 1.0, "steps(1)", null, "top", "60px");
        });
        test("Element.animate() accepts a keyframe sequence with different composite values, but the same composite value for a given offset", () -> {
            Animation animation = createDiv().animate(List.of(Keyframe.of().offset(0.0).composite(Composite.REPLACE).set("left", "10px"),
                    Keyframe.of().offset(0.0).composite(Composite.REPLACE).set("top", "20px"),
                    Keyframe.of().offset(0.5).composite(Composite.ADD).set("left", "30px"),
                    Keyframe.of().offset(0.5).composite(Composite.ADD).set("top", "40px"),
                    Keyframe.of().offset(1.0).composite(Composite.REPLACE).set("left", "50px"),
                    Keyframe.of().offset(1.0).composite(Composite.REPLACE).set("top", "60px")), 2000);
            List<Keyframe> got = ((KeyframeEffect) animation.effect()).keyframes();
            assertEquals(6, got.size());
            assertFrame(got.get(0), (Double) 0.0, 0.0, "linear", Composite.REPLACE, "left", "10px");
            assertFrame(got.get(1), (Double) 0.0, 0.0, "linear", Composite.REPLACE, "top", "20px");
            assertFrame(got.get(2), (Double) 0.5, 0.5, "linear", Composite.ADD, "left", "30px");
            assertFrame(got.get(3), (Double) 0.5, 0.5, "linear", Composite.ADD, "top", "40px");
            assertFrame(got.get(4), (Double) 1.0, 1.0, "linear", Composite.REPLACE, "left", "50px");
            assertFrame(got.get(5), (Double) 1.0, 1.0, "linear", Composite.REPLACE, "top", "60px");
        });
        test("Element.animate() does not accept keyframes with an out-of-bounded positive offset", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(List.of(Keyframe.of().set("opacity", "0"),
                    Keyframe.of().set("opacity", "0.5").offset(2.0),
                    Keyframe.of().set("opacity", "1")), 2000));
        });
        test("Element.animate() does not accept keyframes with an out-of-bounded negative offset", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(List.of(Keyframe.of().set("opacity", "0"),
                    Keyframe.of().set("opacity", "0.5").offset(-1.0),
                    Keyframe.of().set("opacity", "1")), 2000));
        });
        test("Element.animate() does not accept property-indexed keyframes not loosely sorted by offset", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().values("opacity", "0", "1").offsets((Double) 1.0, (Double) 0.0).build(), 2000));
        });
        test("Element.animate() does not accept property-indexed keyframes not loosely sorted by offset even though not all offsets are specified", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().values("opacity", "0", "0.5", "1").offsets((Double) 0.5, (Double) 0.0).build(), 2000));
        });
        test("Element.animate() does not accept property-indexed keyframes with offsets out of range", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().values("opacity", "0", "0.5", "1").offsets((Double) 0.0, (Double) 1.1).build(), 2000));
        });
        test("Element.animate() does not accept keyframes not loosely sorted by offset", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(List.of(Keyframe.of().set("opacity", "0").offset(1.0),
                    Keyframe.of().set("opacity", "1").offset(0.0)), 2000));
        });
        test("Element.animate() does not accept property-indexed keyframes with an invalid easing value", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().values("opacity", "0", "0.5", "1").easings(ease("inherit")).build(), 2000));
        });
        test("Element.animate() does not accept property-indexed keyframes with an invalid easing value as one of the array values", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().values("opacity", "0", "0.5", "1").easings(ease("ease-in"), ease("inherit")).build(), 2000));
        });
        test("Element.animate() does not accept property-indexed keyframe with an invalid easing in the unused part of the array of easings", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().values("left", "10px", "20px", "30px").easings(ease("steps(1)"), ease("steps(2)"), ease("steps(3)"), ease("invalid")).build(), 2000));
        });
        test("Element.animate() does not accept empty property-indexed keyframe with an invalid easing", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("invalid")).build(), 2000));
        });
        test("Element.animate() does not accept empty property-indexed keyframe with an invalid easings array", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("invalid")).build(), 2000));
        });
        test("Element.animate() does not accept a keyframe sequence with an invalid easing value", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(List.of(Keyframe.of().set("opacity", "0").easing("jumpy"),
                    Keyframe.of().set("opacity", "1")), 2000));
        });
        test("Element.animate() accepts a double as an options argument", () -> {
            Animation animation = createDiv().animate(List.of(), 2000);
            EffectTiming timing = ((KeyframeEffect) animation.effect()).timing();
            assertEquals(2000, timing.duration(), 0);
            assertEquals(0, timing.delay(), 0);
            assertEquals(0, timing.endDelay(), 0);
            assertEquals(EffectTiming.Fill.AUTO, timing.fill());
            assertEquals(0, timing.iterationStart(), 0);
            assertEquals(1, timing.iterations(), 0);
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(CgEasings.LINEAR, timing.easing());
        });
        test("Element.animate() accepts a KeyframeAnimationOptions argument", () -> {
            Animation animation = createDiv().animate(List.of(), EffectTiming.of(Double.POSITIVE_INFINITY).fill(EffectTiming.Fill.FORWARDS));
            EffectTiming timing = ((KeyframeEffect) animation.effect()).timing();
            assertEquals(Double.POSITIVE_INFINITY, timing.duration(), 0);
            assertEquals(EffectTiming.Fill.FORWARDS, timing.fill());
            assertEquals(0, timing.delay(), 0);
            assertEquals(0, timing.endDelay(), 0);
            assertEquals(0, timing.iterationStart(), 0);
            assertEquals(1, timing.iterations(), 0);
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(CgEasings.LINEAR, timing.easing());
        });
        test("Element.animate() accepts an absent options argument", () -> {
            Animation animation = createDiv().animate(List.of(), EffectTiming.auto());
            EffectTiming timing = ((KeyframeEffect) animation.effect()).timing();
            assertEquals(0, timing.delay(), 0);
            assertEquals(0, timing.endDelay(), 0);
            assertEquals(EffectTiming.Fill.AUTO, timing.fill());
            assertEquals(0, timing.iterationStart(), 0);
            assertEquals(1, timing.iterations(), 0);
            assertTrue(Double.isNaN(timing.duration()));
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(CgEasings.LINEAR, timing.easing());
        });
        test("Element.animate() accepts a duration of 'auto' using a dictionary object", () -> {
            Animation animation = createDiv().animate(List.of(), EffectTiming.auto());
            EffectTiming timing = ((KeyframeEffect) animation.effect()).timing();
            assertTrue(Double.isNaN(timing.duration()));
            assertEquals(0, animation.effect().computedTiming().activeDuration(), 0);
        });
        test("Element.animate() does not accept invalid delay value: NaN", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().delay(Double.NaN));
        });
        test("Element.animate() does not accept invalid delay value: Infinity", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().delay(Double.POSITIVE_INFINITY));
        });
        test("Element.animate() does not accept invalid delay value: -Infinity", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().delay(Double.NEGATIVE_INFINITY));
        });
        test("Element.animate() does not accept invalid duration value: -1", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.of(-1));
        });
        test("Element.animate() does not accept invalid duration value: -1 using a dictionary object", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().duration(-1));
        });
        test("Element.animate() does not accept invalid duration value: -Infinity", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.of(Double.NEGATIVE_INFINITY));
        });
        test("Element.animate() does not accept invalid duration value: -Infinity using a dictionary object", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().duration(Double.NEGATIVE_INFINITY));
        });
        test("Element.animate() does not accept invalid iterationStart value: -1", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().iterationStart(-1));
        });
        test("Element.animate() does not accept invalid iterationStart value: NaN", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().iterationStart(Double.NaN));
        });
        test("Element.animate() does not accept invalid iterationStart value: Infinity", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().iterationStart(Double.POSITIVE_INFINITY));
        });
        test("Element.animate() does not accept invalid iterationStart value: -Infinity", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().iterationStart(Double.NEGATIVE_INFINITY));
        });
        test("Element.animate() does not accept invalid iterations value: -1", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().iterations(-1));
        });
        test("Element.animate() does not accept invalid iterations value: -Infinity", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().iterations(Double.NEGATIVE_INFINITY));
        });
        test("Element.animate() does not accept invalid iterations value: NaN", () -> {
            assertThrows(IllegalArgumentException.class, () -> EffectTiming.auto().iterations(Double.NaN));
        });
        test("Element.animate() does not accept invalid easing: ''", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: '7'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("7")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'test'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("test")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'initial'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("initial")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'inherit'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("inherit")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'unset'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("unset")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'unrecognized'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("unrecognized")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'var(--x)'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("var(--x)")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'ease-in-out, ease-out'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("ease-in-out, ease-out")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'cubic-bezier(1.1, 0, 1, 1)'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("cubic-bezier(1.1, 0, 1, 1)")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'cubic-bezier(0, 0, 1.1, 1)'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("cubic-bezier(0, 0, 1.1, 1)")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'cubic-bezier(-0.1, 0, 1, 1)'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("cubic-bezier(-0.1, 0, 1, 1)")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'cubic-bezier(0, 0, -0.1, 1)'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("cubic-bezier(0, 0, -0.1, 1)")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'cubic-bezier(0.1, 0, 4, 0.4)'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("cubic-bezier(0.1, 0, 4, 0.4)")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'steps(-1, start)'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("steps(-1, start)")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'steps(0.1, start)'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("steps(0.1, start)")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'steps(3, nowhere)'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("steps(3, nowhere)")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'steps(-3, end)'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("steps(-3, end)")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'function (a){return a}'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("function (a){return a}")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'function (x){return x}'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("function (x){return x}")).build(), 2000));
        });
        test("Element.animate() does not accept invalid easing: 'function(x, y){return 0.3}'", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(Keyframe.indexed().easings(ease("function(x, y){return 0.3}")).build(), 2000));
        });
        test("Element.animate() correctly sets the id attribute when no id is specified", () -> {
            assertEquals("", createDiv().animate(List.of(), 2000).id());
        });
        test("Element.animate() correctly sets the id attribute", () -> {
            assertEquals("test", createDiv().animate(List.of(), 2000).id("test").id());
        });
        test("Element.animate() correctly sets the Animation's timeline", () -> {
            assertEquals(AnimationTimeline.AUTO, createDiv().animate(List.of(), 2000).timeline());
        });
        test("Element.animate() correctly sets the Animation's timeline with no timeline parameter in KeyframeAnimationOptions.", () -> {
            assertEquals(AnimationTimeline.AUTO, createDiv().animate(List.of(), EffectTiming.auto()).timeline());
        });
        test("Element.animate() calls play on the Animation", () -> {
            assertEquals(Animation.PlayState.RUNNING, createDiv().animate(List.of(), 2000).playState());
        });
        test("Element.animate() does NOT trigger a style change event", () -> {
            UIElement div = createDiv();
            inline(div, "transition", "opacity 100s");
            frame(0);
            inline(div, "opacity", "0.5");
            Animation animation = div.animate(Keyframe.indexed().values("opacity", "0", "1").build(), 100 * SEC);
            assertEquals(List.of(animation), div.getAnimations());
        });
        test("animate() with pseudoElement parameter creates an Animation object", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".pseudo::before, .pseudo::after { content: \"x\" } .pseudo { display: list-item }"));
            UIElement div = createDiv();
            div.addClass("pseudo");
            assertNotNull(div.animate(new KeyframeEffect(div, "::before", List.of(), EffectTiming.of(0))));
        });
        test("animate() with pseudoElement an Animation object targeting the correct pseudo-element", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".pseudo::before, .pseudo::after { content: \"x\" } .pseudo { display: list-item }"));
            UIElement div = createDiv();
            div.addClass("pseudo");
            KeyframeEffect effect = (KeyframeEffect) div.animate(new KeyframeEffect(div, "::before", List.of(), EffectTiming.of(0))).effect();
            assertSame(div, effect.target());
            assertEquals("::before", effect.pseudoElement());
        });
        test("animate() with pseudoElement parameter creates an Animation object for ::marker", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".pseudo::before, .pseudo::after { content: \"x\" } .pseudo { display: list-item }"));
            UIElement div = createDiv();
            div.addClass("pseudo");
            assertNotNull(div.animate(new KeyframeEffect(div, "::marker", List.of(), EffectTiming.of(0))));
        });
        test("animate() with pseudoElement an Animation object targeting the correct pseudo-element for ::marker", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".pseudo::before, .pseudo::after { content: \"x\" } .pseudo { display: list-item }"));
            UIElement div = createDiv();
            div.addClass("pseudo");
            KeyframeEffect effect = (KeyframeEffect) div.animate(new KeyframeEffect(div, "::marker", List.of(), EffectTiming.of(0))).effect();
            assertSame(div, effect.target());
            assertEquals("::marker", effect.pseudoElement());
        });
        test("animate() with a non-null invalid pseudoElement '' throws a SyntaxError", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(new KeyframeEffect(div, "", List.of(), EffectTiming.of(0))));
        });
        test("animate() with a non-null invalid pseudoElement 'before' throws a SyntaxError", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(new KeyframeEffect(div, "before", List.of(), EffectTiming.of(0))));
        });
        test("animate() with a non-null invalid pseudoElement ':abc' throws a SyntaxError", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(new KeyframeEffect(div, ":abc", List.of(), EffectTiming.of(0))));
        });
        test("animate() with a non-null invalid pseudoElement '::abc' throws a SyntaxError", () -> {
            UIElement div = createDiv();
            assertThrows(IllegalArgumentException.class, () -> div.animate(new KeyframeEffect(div, "::abc", List.of(), EffectTiming.of(0))));
        });
        test("Finished fill animation doesn't replace animation on a different pseudoElement", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".pseudo::before, .pseudo::after { content: \"x\" } .pseudo { display: list-item }"));
            UIElement div = createDiv();
            div.addClass("pseudo");
            Animation before = div.animate(new KeyframeEffect(div, "::before", Keyframe.indexed().values("opacity", "1", "0").build(), EffectTiming.of(1).fill(EffectTiming.Fill.BOTH)));
            Animation after = div.animate(new KeyframeEffect(div, "::after", Keyframe.indexed().values("opacity", "1", "0").build(), EffectTiming.of(1).fill(EffectTiming.Fill.BOTH)));
            finished(before);
            finished(after);
            assertEquals(Animation.ReplaceState.ACTIVE, before.replaceState());
            assertEquals(Animation.ReplaceState.ACTIVE, after.replaceState());
        });
        test("Element.animate() correctly sets the Animation's timeline with DocumentTimeline in KeyframeAnimationOptions.", () -> {
            UIElement div = createDiv();
            assertNotNull(div.animate(new KeyframeEffect(div, List.of(), EffectTiming.auto()), document.timeline()).timeline());
        });
        leaveOut("Element.animate() accepts a property-indexed keyframes specification with an invalid value", "a value CSS refuses throws here");
        leaveOut("Element.animate() accepts a one property two value property-indexed keyframes specification where the first value is invalid", "a value CSS refuses throws here");
        leaveOut("Element.animate() accepts a one property two value property-indexed keyframes specification where the second value is invalid", "a value CSS refuses throws here");
        leaveOut("Element.animate() accepts a single keyframe sequence with string offset", "Java's types can't express it");
        leaveOut("Element.animate() accepts a single keyframe sequence with a single calc() offset", "Java's types can't express it");
        leaveOut("Element.animate() does not accept property-indexed keyframes with an invalid composite value", "Java's types can't express it");
        leaveOut("Element.animate() does not accept property-indexed keyframes with an invalid composite value as one of the array values", "Java's types can't express it");
        leaveOut("Element.animate() does not accept keyframes with an invalid composite value", "Java's types can't express it");
        leaveOut("Element.animate() does not accept invalid duration value: NaN", "NaN is how auto is said here");
        leaveOut("Element.animate() does not accept invalid duration value: NaN using a dictionary object", "NaN is how auto is said here");
        leaveOut("Element.animate() does not accept invalid duration value: \"abc\"", "Java's types can't express it");
        leaveOut("Element.animate() does not accept invalid duration value: \"abc\" using a dictionary object", "Java's types can't express it");
        leaveOut("Element.animate() does not accept invalid duration value: \"100\" using a dictionary object", "Java's types can't express it");
        leaveOut("animate() with pseudoElement parameter without content creates an Animation object", "a pseudo-element with no content is not made");
        leaveOut("animate() with pseudoElement without content creates an Animation object targeting the correct pseudo-element", "a pseudo-element with no content is not made");
        leaveOut("animate() with pseudoElement parameter creates an Animation object for ::first-line", "an effect here animates ::before, ::after and ::marker");
        leaveOut("animate() with pseudoElement an Animation object targeting the correct pseudo-element for ::first-line", "an effect here animates ::before, ::after and ::marker");
        leaveOut("animate() with pseudoElement ::placeholder does not throw", "an effect here animates ::before, ::after and ::marker");
        leaveOut("Element.animate() creates an Animation object in the relevant realm of the target element", "Java has no realms or documents in frames");
        leaveOut("Element.animate() creates an Animation object with a KeyframeEffect that is created in the relevant realm of the target element", "Java has no realms or documents in frames");
        leaveOut("Element.animate() correctly sets the Animation's timeline when triggered on an element in a different document", "Java has no realms or documents in frames");
        leaveOut("Element.animate() correctly sets the Animation's timeline with undefined timeline in KeyframeAnimationOptions.", "Java's types can't express it");
        leaveOut("Element.animate() correctly sets the Animation's timeline with null timeline in KeyframeAnimationOptions.", "Java's types can't express it");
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
