package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

import org.joml.Matrix4f;

final class CommitStyles extends WaapiPage {

    CommitStyles() {
        super("web-animations/interfaces/Animation/commitStyles.html");
        test("Throws if the target element is a pseudo element", () -> {
            UIElement div = createDiv();
            frame(0);
            KeyframeEffect effect = new KeyframeEffect(div, List.of(Keyframe.at(1).set("opacity", "0")), EffectTiming.of(1));
            effect.pseudoElement("::before");
            Animation animation = new Animation(effect, AnimationTimeline.AUTO);
            assertThrows(IllegalStateException.class, animation::commitStyles);
        });
        test("Checks the pseudo element condition before the not rendered condition", () -> {
            UIElement div = createDiv();
            frame(0);
            KeyframeEffect effect = new KeyframeEffect(div, List.of(Keyframe.at(1).set("opacity", "0")), EffectTiming.of(1));
            effect.pseudoElement("::before");
            Animation animation = new Animation(effect, AnimationTimeline.AUTO);
            div.removeSelf();
            assertThrows(IllegalStateException.class, animation::commitStyles);
        });
        test("Throws if the target effect is disconnected", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "0"));
            div.removeSelf();
            assertThrows(IllegalStateException.class, animation::commitStyles);
        });
        test("Throws if the target effect is display:none", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "0"));
            inline(div, "display", "none");
            frame(0);
            assertThrows(IllegalStateException.class, animation::commitStyles);
        });
        test("Throws if the target effect's ancestor is display:none", () -> {
            UIElement container = createDiv(), div = createDiv();
            container.append(div);
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "0"));
            inline(container, "display", "none");
            frame(0);
            assertThrows(IllegalStateException.class, animation::commitStyles);
        });
        test("Treats display:contents as rendered", () -> {
            UIElement container = createDiv(), div = createDiv();
            container.append(div);
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "0"));
            inline(container, "display", "contents");
            frame(0);
            animation.commitStyles();
        });
        test("Treats display:contents in a display:none subtree as not rendered", () -> {
            UIElement container = createDiv(), div = createDiv();
            container.append(div);
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "0"));
            inline(div, "display", "contents");
            inline(container, "display", "none");
            frame(0);
            assertThrows(IllegalStateException.class, animation::commitStyles);
        });
        test("Commits styles", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "0.2"));
            animation.finish();
            animation.commitStyles();
            frame(0);
            assertEquals(0.2f, number(div, "opacity"), 0.0001f);
        });
        test("Commits styles for backwards animation", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(0).set("opacity", "0.5"), Keyframe.at(1).set("opacity", "1"));
            animation.playbackRate(-1);
            animation.finish();
            animation.commitStyles();
            frame(0);
            assertEquals(0.5f, number(div, "opacity"), 0.0001f);
        });
        test("Commits values calculated mid-interval", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1000), Keyframe.at(0).set("opacity", "0.2"), Keyframe.at(1).set("opacity", "0.7"));
            animation.currentTime(500);
            animation.commitStyles();
            animation.cancel();
            frame(0);
            assertEquals(0.45f, number(div, "opacity"), 0.0001f);
        });
        test("Commits values during the start delay", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1000).delay(1000), Keyframe.at(1).set("opacity", "1"));
            animation.currentTime(500);
            animation.commitStyles();
            animation.cancel();
            frame(0);
            assertEquals(0f, number(div, "opacity"), 0.0001f);
        });
        test("Commits value after the active interval", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1000).delay(1000), Keyframe.at(1).set("opacity", "1"));
            animation.currentTime(2100);
            animation.commitStyles();
            frame(0);
            assertEquals(0f, number(div, "opacity"), 0.0001f);
        });
        test("Commits the intermediate value of an animation in the middle of stack", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            frame(0);
            Animation a = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(1).set("opacity", "0.2"));
            Animation b = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.NONE), Keyframe.at(1).set("opacity", "0.2").composite(Composite.ADD));
            Animation c = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.NONE), Keyframe.at(1).set("opacity", "0.3").composite(Composite.ADD));
            a.persist();
            b.persist();
            frames(3);
            b.commitStyles();
            a.cancel();
            frame(0);
            assertEquals(0.4f, number(div, "opacity"), 0.0001f);
        });
        test("Commits the intermediate value of an animation up to the middle of the stack", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            frame(0);
            Animation a = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "0.2"));
            Animation b = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.NONE), Keyframe.at(1).set("opacity", "0.2").composite(Composite.ADD));
            Animation c = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.NONE), Keyframe.at(1).set("opacity", "0.3").composite(Composite.ADD));
            a.persist();
            b.persist();
            frames(3);
            a.commitStyles();
            b.commitStyles();
            frame(0);
            assertEquals(0.4f, number(div, "opacity"), 0.0001f);
        });
        test("Commits styles for an animation that has been removed", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            frame(0);
            Animation a = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "0.2"));
            Animation b = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "0.3"));
            frames(3);
            b.cancel();
            a.commitStyles();
            frame(0);
            assertEquals(0.2f, number(div, "opacity"), 0.0001f);
        });
        test("Calling commitStyles() on a canceled animation with a removed replace state does not throw", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(1).set("opacity", "0.2"));
            frames(3);
            Animation replacing = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(1).set("opacity", "0.3"));
            frames(3);
            assertEquals(Animation.ReplaceState.REMOVED, animation.replaceState());
            animation.cancel();
            assertEquals(Animation.ReplaceState.REMOVED, animation.replaceState());
            assertNull(animation.currentTime());
            animation.commitStyles();
        });
        test("Does not commit the value of the replacing animation when committing a canceled animation with a removed replace state", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(1).set("opacity", "0.2"));
            frames(3);
            Animation replacing = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(1).set("opacity", "0.3"));
            frames(3);
            assertEquals(Animation.ReplaceState.REMOVED, animation.replaceState());
            animation.cancel();
            animation.commitStyles();
            replacing.cancel();
            frame(0);
            assertEquals(0.1f, number(div, "opacity"), 0.0001f);
        });
        test("Does not commit values of animations with a higher composite order when the animation is not in effect", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            frame(0);
            Animation a = animate(div, EffectTiming.of(1000).delay(1000), Keyframe.at(1).set("opacity", "0.2"));
            Animation b = animate(div, EffectTiming.of(1000), Keyframe.at(1).set("opacity", "0.5"));
            a.currentTime(500);
            b.currentTime(500);
            a.commitStyles();
            a.cancel();
            b.cancel();
            frame(0);
            assertEquals(0.1f, number(div, "opacity"), 0.0001f);
        });
        test("Commits values of animations with a lower composite order when the animation is not in effect", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            frame(0);
            Animation a = animate(div, EffectTiming.of(1000), Keyframe.at(1).set("opacity", "0.2"));
            Animation b = animate(div, EffectTiming.of(1000).delay(1000), Keyframe.at(1).set("opacity", "0.5"));
            Animation c = animate(div, EffectTiming.of(1000), Keyframe.at(1).set("opacity", "0.7"));
            a.currentTime(500);
            b.currentTime(500);
            c.currentTime(500);
            b.commitStyles();
            a.cancel();
            b.cancel();
            c.cancel();
            frame(0);
            assertEquals(0.15f, number(div, "opacity"), 0.0001f);
        });
        test("Commit composites on top of the underlying value", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            frame(0);
            Animation a = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(1).set("opacity", "0.2").composite(Composite.ADD));
            Animation b = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.NONE), Keyframe.at(1).set("opacity", "0.2").composite(Composite.ADD));
            Animation c = animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.NONE), Keyframe.at(1).set("opacity", "0.3").composite(Composite.ADD));
            a.persist();
            b.persist();
            frames(3);
            b.commitStyles();
            a.cancel();
            frame(0);
            assertEquals(0.5f, number(div, "opacity"), 0.0001f);
        });
        test("Commit styles of an animation when another animation runs with a different prop", () -> {
            UIElement div = createDiv();
            inline(div, "left", "0px");
            frame(0);
            inline(div, "top", "0px");
            Animation a = animate(div, EffectTiming.of(30000), Keyframe.at(1).set("left", "200px"));
            Animation b = animate(div, EffectTiming.of(50000), Keyframe.at(1).set("top", "200px"));
            a.finish();
            a.commitStyles();
            assertSame(div, "left", "200px");
            b.finish();
            b.commitStyles();
            assertSame(div, "top", "200px");
        });
        test("Commits logical properties", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("margin-inline-start", "20px"));
            animation.finish();
            animation.commitStyles();
            assertSame(div, "margin-left", "20px");
        });
        test("Commits logical properties as physical properties", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("margin-inline-start", "20px"));
            animation.finish();
            animation.commitStyles();
            animation.cancel();
            assertSame(div, "margin-left", "20px");
        });
        test("Commits em units as pixel values", () -> {
            UIElement div = createDiv();
            inline(div, "font-size", "10px");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("width", "10em"));
            animation.finish();
            animation.commitStyles();
            animation.cancel();
            frame(0);
            assertEquals(100f, div.box().width(), 0.01f);
            inline(div, "font-size", "20px");
            frame(0);
            assertEquals("a new font size has no effect", 100f, div.box().width(), 0.01f);
        });
        test("Commits custom variables", () -> {
            UIElement div = createDiv();
            frame(0);
            div.getStyle().setInlineVariable("--target", "0.5");
            inline(div, "opacity", "var(--target)");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("--target", "0.8"));
            animation.finish();
            animation.commitStyles();
            animation.cancel();
            frame(0);
            assertEquals(0.8f, number(div, "opacity"), 0.0001f);
        });
        test("Commits variable references as their computed values", () -> {
            UIElement div = createDiv();
            frame(0);
            div.getStyle().setInlineVariable("--target", "0.5");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "var(--target)"));
            animation.finish();
            animation.commitStyles();
            animation.cancel();
            frame(0);
            assertEquals(0.5f, number(div, "opacity"), 0.0001f);
            div.getStyle().setInlineVariable("--target", "1");
            frame(0);
            assertEquals(0.5f, number(div, "opacity"), 0.0001f);
        });
        test("Commits relative line-height", () -> {
            UIElement div = createDiv();
            inline(div, "font-size", "10px");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("line-height", "1.5"));
            animation.finish();
            animation.commitStyles();
            animation.cancel();
            assertSame(div, "line-height", "1.5");
            inline(div, "font-size", "20px");
            assertSame(div, "line-height", "1.5");
        });
        test("Commits transforms", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("transform", "translate(20px, 20px)"));
            animation.finish();
            animation.commitStyles();
            animation.cancel();
            assertSame(div, "transform", "translate(20px, 20px)");
        });
        test("Commits styles for individual transform properties", () -> {
            UIElement div = createDiv();
            inline(div, "translate", "100px");
            frame(0);
            inline(div, "rotate", "45deg");
            inline(div, "scale", "2");
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("translate", "200px").set("rotate", "90deg").set("scale", "3"));
            animation.finish();
            animation.commitStyles();
            animation.cancel();
            assertSame(div, "translate", "200px");
            assertSame(div, "rotate", "90deg");
            assertSame(div, "scale", "3");
        });
        test("Commits transforms as a transform list", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("transform", "translate(20px, 20px)"));
            animation.finish();
            animation.commitStyles();
            animation.cancel();
            assertSame(div, "transform", "translate(20px, 20px)");
        });
        test("Commits matrix-interpolated relative transforms", () -> {
            UIElement div = createDiv();
            inline(div, "width", "200px");
            frame(0);
            inline(div, "height", "200px");
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1000), Keyframe.at(0).set("transform", "translate(100%, 0%)"), Keyframe.at(1).set("transform", "scale(3)"));
            animation.currentTime(500);
            animation.commitStyles();
            animation.cancel();
            frame(0);
            Transform committed = (Transform) (Object) div.getStyle().getComputed(StylePropertyRegistry.byName("transform"));
            Matrix4f matrix = committed.applyTo(new Matrix4f(), 0, 0, 200, 200, 0, 0);
            assertEquals(2f, matrix.m00(), 0.001f);
            assertEquals(2f, matrix.m11(), 0.001f);
            assertEquals(100f, matrix.m30(), 0.001f);
            assertEquals(0f, matrix.m31(), 0.001f);
        });
        test("Commits 'none' transform", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(1000), Keyframe.at(0).set("transform", "none"), Keyframe.at(1).set("transform", "none"));
            animation.currentTime(500);
            animation.commitStyles();
            animation.cancel();
            assertSame(div, "transform", "none");
        });
        test("Commits shorthand styles", () -> {
            UIElement div = createDiv();
            frame(0);
            for (String side : SIDES) inline(div, "margin-" + side, "10px");
            Animation animation = animate(div, EffectTiming.of(1), Keyframe.at(1).set("margin", "20px"));
            animation.finish();
            animation.commitStyles();
            animation.cancel();
            assertSame(div, "margin-left", "20px");
        });
        leaveOut("Throws if the target element is not something with a style attribute");
        leaveOut("Triggers mutation observers when updating style");
        leaveOut("Does NOT trigger mutation observers when the change to style is redundant");
    }

    private static final String[] SIDES = {"top", "right", "bottom", "left"};

    private int rules;

    /** The page's {@code element.style.property = css}, as a rule of its own, under what is committed inline. */
    private void inline(UIElement element, String property, String css) {
        String name = "w" + rules++;
        element.addClass(name);
        document.styles().addStylesheet(StyleSheet.parse("." + name + " { " + property + ": " + css + " }"));
    }

    private float number(UIElement element, String property) {
        return ((Number) (Object) element.getStyle().getComputed(StylePropertyRegistry.byName(property))).floatValue();
    }

    /** {@code element}'s computed value is what an element given {@code css} computes. */
    private void assertSame(UIElement element, String property, String css) {
        UIElement reference = createDiv();
        inline(reference, "font-size", "10px");
        inline(reference, property, css);
        frame(0);
        assertEquals(computed(reference, property), computed(element, property));
    }

    private static String computed(UIElement element, String property) {
        return String.valueOf((Object) element.getStyle().getComputed(StylePropertyRegistry.byName(property)));
    }
}
