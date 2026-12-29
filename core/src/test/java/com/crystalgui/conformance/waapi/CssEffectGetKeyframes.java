package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.List;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import com.crystalgui.style.sheet.KeyframesRule;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/KeyframeEffect-getKeyframes.tentative.html}. */
final class CssEffectGetKeyframes extends CssPage {

    CssEffectGetKeyframes() {
        super("css/css-animations/KeyframeEffect-getKeyframes.tentative.html",
                "@keyframes anim-empty { } @keyframes anim-empty-frames { from { } to { } } @keyframes anim-only-timing { from { animation-timing-function: linear; } to { } } @keyframes anim-keyframe-timing-var { from { color: rgb(0, 0, 0); animation-timing-function: var(--kf_ease); } to { color: rgb(255, 255, 255); } } @keyframes anim-only-non-animatable { from { animation-duration: 3s; } to { animation-duration: 5s; } } @keyframes anim-simple { from { color: rgb(0, 0, 0); } to { color: rgb(255, 255, 255); } } @keyframes anim-simple-three { from { color: rgb(0, 0, 0); } 50% { color: rgb(0, 0, 255); } to { color: rgb(255, 255, 255); } } @keyframes anim-simple-timing { from { color: rgb(0, 0, 0); animation-timing-function: linear; } 50% { color: rgb(0, 0, 255); animation-timing-function: ease-in-out; } to { color: rgb(255, 255, 255); animation-timing-function: step-end; } } @keyframes anim-simple-timing-some { from { color: rgb(0, 0, 0); animation-timing-function: linear; } 50% { color: rgb(0, 0, 255); } to { color: rgb(255, 255, 255); } } @keyframes anim-simple-composite { from { color: rgb(0, 0, 0); animation-composition: replace; } 50% { color: rgb(0, 0, 255); animation-composition: add; } to { color: rgb(255, 255, 255); animation-composition: accumulate; } } @keyframes anim-simple-composite-some { from { color: rgb(0, 0, 0); animation-composition: add; } 50% { color: rgb(0, 0, 255); } to { color: rgb(255, 255, 255); } } @keyframes anim-simple-shorthand { from { margin: 8px; } to { margin: 16px; } } @keyframes anim-omit-to { from { color: rgb(0, 0, 255); } } @keyframes anim-omit-from { to { color: rgb(0, 0, 255); } } @keyframes anim-omit-from-to { 50% { color: rgb(0, 0, 255); } } @keyframes anim-partially-omit-to { from { margin-top: 50px; margin-bottom: 100px; } to { margin-top: 150px !important; margin-bottom: 200px; } } @keyframes anim-different-props { from { color: rgb(0, 0, 0); margin-top: 8px; } 25% { color: rgb(0, 0, 255); } 75% { margin-top: 12px; } to { color: rgb(255, 255, 255); margin-top: 16px } } @keyframes anim-different-props-and-easing { from { color: rgb(0, 0, 0); margin-top: 8px; animation-timing-function: linear; } 25% { color: rgb(0, 0, 255); animation-timing-function: step-end; } 75% { margin-top: 12px; animation-timing-function: ease-in; } to { color: rgb(255, 255, 255); margin-top: 16px } } @keyframes anim-merge-offset { from { color: rgb(0, 0, 0); } to { color: rgb(255, 255, 255); } from { margin-top: 8px; } to { margin-top: 16px; } } @keyframes anim-merge-offset-and-easing { from { color: rgb(0, 0, 0); animation-timing-function: step-end; } to { color: rgb(255, 255, 255); } from { margin-top: 8px; animation-timing-function: linear; } to { margin-top: 16px; } from { font-size: 16px; animation-timing-function: step-end; } to { font-size: 32px; } from { padding-left: 2px; animation-timing-function: linear; } to { padding-left: 4px; } } @keyframes anim-no-merge-equiv-easing { from { margin-top: 0px; animation-timing-function: steps(1, end); } from { margin-right: 0px; animation-timing-function: step-end; } from { margin-bottom: 0px; animation-timing-function: steps(1); } 50% { margin-top: 10px; animation-timing-function: step-end; } 50% { margin-right: 10px; animation-timing-function: step-end; } 50% { margin-bottom: 10px; animation-timing-function: step-end; } to { margin-top: 20px; margin-right: 20px; margin-bottom: 20px; } } @keyframes anim-merge-offset-and-composite { from { color: rgb(0, 0, 0); animation-composition: add; } to { color: rgb(255, 255, 255); } from { margin-top: 8px; animation-composition: accumulate; } to { margin-top: 16px; } from { font-size: 16px; animation-composition: add; } to { font-size: 32px; } from { padding-left: 2px; animation-composition: accumulate; } to { padding-left: 4px; } } @keyframes anim-merge-offset-easing-and-composite { from { color: rgb(0, 0, 0); animation-composition: add; } to { color: rgb(255, 255, 255); } from { margin-top: 8px; animation-composition: accumulate; } to { margin-top: 16px; } from { font-size: 16px; animation-composition: add; animation-timing-function: linear; } to { font-size: 32px; } from { padding-left: 2px; animation-composition: accumulate; } to { padding-left: 4px; } } @keyframes anim-overriding { from { padding-top: 50px } 50%, from { padding-top: 30px } 75%, 85%, 50% { padding-top: 20px } 100%, 85% { padding-top: 70px } 85.1% { padding-top: 60px } 85% { padding-top: 30px } } @keyframes anim-filter { to { filter: blur(5px) sepia(60%) saturate(30%); } } @keyframes anim-filter-drop-shadow { from { filter: drop-shadow(10px 10px 10px rgb(0, 255, 0)); } to { filter: drop-shadow(50px 30px 10px rgb(255, 0, 0)); } } @keyframes anim-text-shadow { to { text-shadow: none; } } @keyframes anim-background-size { to { background-size: 50%, 6px, contain } } :root { --var-100px: 100px; --end-color: rgb(255, 0, 0); } @keyframes anim-variables { to { transform: translate(var(--var-100px), 0) } } @keyframes anim-variables-shorthand { to { margin: var(--var-100px) } } @keyframes anim-custom-property-in-keyframe { to { --end-color: rgb(0, 255, 0); color: var(--end-color) } } @keyframes anim-only-custom-property-in-keyframe { from { transform: translate(100px, 0) } to { --not-used: 200px } } @keyframes anim-only-timing-function-for-from-and-to { from, to { animation-timing-function: linear } 50% { left: 10px } }");
        css("KeyframeEffect.getKeyframes() returns expected frames for a simple animation", () -> {
            UIElement div = addDiv("animation", "anim-simple 100s");
            assertFrames(frames(div), "0 ease auto color: rgb(0, 0, 0)", "1 ease auto color: rgb(255, 255, 255)");
        });
        css("KeyframeEffect.getKeyframes() returns frames with expected easing values, when the easing comes from animation-timing-function on the element", () -> {
            for (String easing : List.of("ease", "linear", "ease-in", "ease-out", "ease-in-out", "steps(1, start)", "steps(2, start)",
                    "steps(1)", "steps(2)", "cubic-bezier(0, 0, 1, 1)", "cubic-bezier(0, 0.25, 0.75, 1)")) {
                List<Keyframe> frames = frames(addDiv("animation", "anim-simple-three 100s " + easing));
                assertEquals(3, frames.size());
                for (Keyframe each : frames) assertEquals(easing(easing), each.easing());
            }
        });
        css("KeyframeEffect.getKeyframes() returns frames with expected easing values, when the easing is specified on each keyframe", () -> {
            UIElement div = addDiv("animation", "anim-simple-timing 100s");
            List<Keyframe> frames = frames(div);
            assertEquals(3, frames.size());
            assertEquals(easing("linear"), frames.get(0).easing());
            assertEquals(easing("ease-in-out"), frames.get(1).easing());
            assertEquals(easing("steps(1)"), frames.get(2).easing());
        });
        css("KeyframeEffect.getKeyframes() returns frames with expected easing values, when the easing is specified on some keyframes", () -> {
            UIElement div = addDiv("animation", "anim-simple-timing-some 100s step-start");
            List<Keyframe> frames = frames(div);
            assertEquals(3, frames.size());
            assertEquals(easing("linear"), frames.get(0).easing());
            assertEquals(easing("steps(1, start)"), frames.get(1).easing());
            assertEquals(easing("steps(1, start)"), frames.get(2).easing());
        });
        css("KeyframeEffect.getKeyframes() returns animation-wide easing for var() keyframe easing", () -> {
            UIElement div = addDiv("--kf_ease", "steps(2, start)", "animation", "anim-keyframe-timing-var 100s linear");
            assertEquals(easing("linear"), div.getAnimations().get(0).effect().timing().easing());
            List<Keyframe> frames = frames(div);
            assertEquals(2, frames.size());
            assertEquals(easing("linear"), frames.get(0).easing());
            assertEquals(easing("linear"), frames.get(1).easing());
        });
        css("KeyframeEffect.getKeyframes() returns frames with expected composite values, when the composite is set on the effect using animation-composition on the element", () -> {
            for (String composite : List.of("replace", "add", "accumulate")) {
                List<Keyframe> frames = frames(addDiv("animation", "anim-simple-three 100s", "animation-composition", composite));
                assertEquals(3, frames.size());
                for (Keyframe each : frames) assertNull(each.composite());
            }
        });
        css("KeyframeEffect.getKeyframes() returns frames with expected composite values, when the composite is specified on each keyframe", () -> {
            UIElement div = addDiv("animation", "anim-simple-composite 100s");
            List<Keyframe> frames = frames(div);
            assertEquals(3, frames.size());
            assertEquals(Composite.REPLACE, frames.get(0).composite());
            assertEquals(Composite.ADD, frames.get(1).composite());
            assertEquals(Composite.ACCUMULATE, frames.get(2).composite());
        });
        css("KeyframeEffect.getKeyframes() returns frames with expected composite values, when the composite is specified on some keyframes", () -> {
            UIElement div = addDiv("animation", "anim-simple-composite-some 100s", "animation-composition", "accumulate");
            List<Keyframe> frames = frames(div);
            assertEquals(3, frames.size());
            assertEquals(Composite.ADD, frames.get(0).composite());
            assertNull(frames.get(1).composite());
            assertNull(frames.get(2).composite());
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for a simple animation that specifies a single shorthand property", () -> {
            UIElement div = addDiv("animation", "anim-simple-shorthand 100s");
            assertFrames(frames(div), "0 ease auto margin-top: 8px; margin-right: 8px; margin-bottom: 8px; margin-left: 8px", "1 ease auto margin-top: 16px; margin-right: 16px; margin-bottom: 16px; margin-left: 16px");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for an animation with a 0% keyframe and no 100% keyframe", () -> {
            UIElement div = addDiv("animation", "anim-omit-to 100s");
            style(div, "color", "rgb(255, 255, 255)");
            assertFrames(frames(div), "0 ease auto color: rgb(0, 0, 255)", "1 ease replace color: rgb(255, 255, 255)");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for an animation with a 100% keyframe and no 0% keyframe", () -> {
            UIElement div = addDiv("animation", "anim-omit-from 100s");
            style(div, "color", "rgb(255, 255, 255)");
            assertFrames(frames(div), "0 ease replace color: rgb(255, 255, 255)", "1 ease auto color: rgb(0, 0, 255)");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for an animation with no 0% or 100% keyframe but with a 50% keyframe", () -> {
            UIElement div = addDiv("animation", "anim-omit-from-to 100s");
            style(div, "color", "rgb(255, 255, 255)");
            assertFrames(frames(div), "0 ease replace color: rgb(255, 255, 255)", "0.5 ease auto color: rgb(0, 0, 255)", "1 ease replace color: rgb(255, 255, 255)");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for an animation with a partially complete 100% keyframe (because the !important rule is ignored)", () -> {
            UIElement div = addDiv("animation", "anim-partially-omit-to 100s");
            style(div, "margin-top", "250px");
            assertFrames(frames(div), "0 ease auto margin-top: 50px; margin-bottom: 100px", "1 ease auto margin-top: 250px; margin-bottom: 200px");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for an animation with different properties on different keyframes, all with the same easing function", () -> {
            UIElement div = addDiv("animation", "anim-different-props 100s");
            assertFrames(frames(div), "0 ease auto color: rgb(0, 0, 0); margin-top: 8px", "0.25 ease auto color: rgb(0, 0, 255)", "0.75 ease auto margin-top: 12px", "1 ease auto color: rgb(255, 255, 255); margin-top: 16px");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for an animation with different properties on different keyframes, with a different easing function on each", () -> {
            UIElement div = addDiv("animation", "anim-different-props-and-easing 100s");
            assertFrames(frames(div), "0 linear auto color: rgb(0, 0, 0); margin-top: 8px", "0.25 steps(1) auto color: rgb(0, 0, 255)", "0.75 ease-in auto margin-top: 12px", "1 ease auto color: rgb(255, 255, 255); margin-top: 16px");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for an animation with multiple keyframes for the same time, and all with the same easing function", () -> {
            UIElement div = addDiv("animation", "anim-merge-offset 100s");
            assertFrames(frames(div), "0 ease auto color: rgb(0, 0, 0); margin-top: 8px", "1 ease auto color: rgb(255, 255, 255); margin-top: 16px");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for an animation with multiple keyframes for the same time and with different easing functions", () -> {
            UIElement div = addDiv("animation", "anim-merge-offset-and-easing 100s");
            assertFrames(frames(div), "0 steps(1) auto color: rgb(0, 0, 0); font-size: 16px", "0 linear auto margin-top: 8px; padding-left: 2px", "1 ease auto color: rgb(255, 255, 255); font-size: 32px; margin-top: 16px; padding-left: 4px");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for an animation with multiple keyframes for the same time and with different but equivalent easing functions", () -> {
            UIElement div = addDiv("animation", "anim-no-merge-equiv-easing 100s");
            assertFrames(frames(div), "0 steps(1) auto margin-top: 0px; margin-right: 0px; margin-bottom: 0px", "0.5 steps(1) auto margin-top: 10px; margin-right: 10px; margin-bottom: 10px", "1 ease auto margin-top: 20px; margin-right: 20px; margin-bottom: 20px");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for an animation with multiple keyframes for the same time and with different composite operations", () -> {
            UIElement div = addDiv("animation", "anim-merge-offset-and-composite 100s");
            assertFrames(frames(div), "0 ease add color: rgb(0, 0, 0); font-size: 16px", "0 ease accumulate margin-top: 8px; padding-left: 2px", "1 ease auto color: rgb(255, 255, 255); font-size: 32px; margin-top: 16px; padding-left: 4px");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for overlapping keyframes", () -> {
            UIElement div = addDiv("animation", "anim-overriding 100s");
            assertFrames(frames(div), "0 ease auto padding-top: 30px", "0.5 ease auto padding-top: 20px", "0.75 ease auto padding-top: 20px", "0.85 ease auto padding-top: 30px", "0.851 ease auto padding-top: 60px", "1 ease auto padding-top: 70px");
        });
        css("KeyframeEffect.getKeyframes() returns expected values for animation with drop-shadow of filter property", () -> {
            UIElement div = addDiv("animation", "anim-filter-drop-shadow 100s");
            assertFrames(frames(div), "0 ease auto filter: drop-shadow(rgb(0, 255, 0) 10px 10px 10px)", "1 ease auto filter: drop-shadow(rgb(255, 0, 0) 50px 30px 10px)");
        });
        css("KeyframeEffect.getKeyframes() returns expected values for animations with text-shadow properties and missing keyframes", () -> {
            UIElement div = addDiv("text-shadow", "1px 1px 2px rgb(0, 0, 0), 0 0 16px rgb(0, 0, 255), 0 0 3.2px rgb(0, 0, 255)",
                    "animation", "anim-text-shadow 100s");
            assertFrames(frames(div), "0 ease replace text-shadow: rgb(0, 0, 0) 1px 1px 2px, rgb(0, 0, 255) 0px 0px 16px, rgb(0, 0, 255) 0px 0px 3.2px", "1 ease auto text-shadow: none");
        });
        css("KeyframeEffect.getKeyframes() returns expected values for animations with background-size properties and missing keyframes", () -> {
            UIElement div = addDiv("animation", "anim-background-size 100s");
            assertFrames(frames(div), "0 ease replace background-size: auto", "1 ease auto background-size: 50%, 6px, contain");
            style(div, "background-size", "30px auto, 40% auto, auto");
            assertFrames(frames(div), "0 ease replace background-size: 30px auto, 40% auto, auto", "1 ease auto background-size: 50%, 6px, contain");
        });
        css("KeyframeEffect.getKeyframes() returns expected values for animations with CSS variables as keyframe values", () -> {
            UIElement div = addDiv("animation", "anim-variables 100s");
            assertFrames(frames(div), "0 ease replace transform: none", "1 ease auto transform: translate(100px)");
        });
        css("KeyframeEffect.getKeyframes() returns expected values for animations with CSS variables as keyframe values in a shorthand property", () -> {
            UIElement div = addDiv("animation", "anim-variables-shorthand 100s");
            assertFrames(frames(div), "0 ease replace margin-top: 0px; margin-right: 0px; margin-bottom: 0px; margin-left: 0px", "1 ease auto margin-top: 100px; margin-right: 100px; margin-bottom: 100px; margin-left: 100px");
        });
        css("KeyframeEffect.getKeyframes() returns expected values for animations with a CSS variable which is overriden by the value in keyframe", () -> {
            UIElement div = addDiv("animation", "anim-custom-property-in-keyframe 100s steps(2, start)");
            style(div, "color", "rgb(0, 0, 0)");
            assertFrames(frames(div), "0 steps(2, start) replace color: rgb(0, 0, 0)", "1 steps(2, start) auto color: rgb(0, 255, 0)");
        });
        css("KeyframeEffect.getKeyframes() returns expected values for animations with only custom property in a keyframe", () -> {
            UIElement div = addDiv("animation", "anim-only-custom-property-in-keyframe 100s");
            assertFrames(frames(div), "0 ease auto transform: translate(100px)", "1 ease auto transform: none");
        });
        css("KeyframeEffect.getKeyframes() reflects changes to @keyframes rules", () -> {
            sheet.insertKeyframes("@keyframes anim-custom { to { left: 100px } }");
            UIElement div = addDiv("animation", "anim-custom 100s");
            List<Keyframe> before = frames(div);
            assertFrame(before.get(before.size() - 1), "1 ease auto left: 100px");
            KeyframesRule rule = sheet.keyframesRule("anim-custom");
            rule.deleteRule("100%");
            rule.appendRule("to { left: 200px }");
            frame(0);
            List<Keyframe> after = frames(div);
            assertFrame(after.get(after.size() - 1), "1 ease auto left: 200px");
        });
        css("KeyframeEffect.getKeyframes() returns expected values for animations with implicit values and a non-default timingfunction specified for 0% and 100%", () -> {
            UIElement div = addDiv("animation", "anim-only-timing-function-for-from-and-to 100s");
            assertFrames(frames(div), "0 linear auto", "0 ease replace left: auto", "0.5 ease auto left: 10px", "1 linear auto", "1 ease replace left: auto");
        });
        leaveOut("KeyframeEffect.getKeyframes() returns no frames for various kinds of empty animations", "Chrome fails it too");
        leaveOut("KeyframeEffect.getKeyframes() returns expected frames for an animation with multiple keyframes for the same time and with different easing functions and composite operations", "Chrome fails it too");
        leaveOut("KeyframeEffect.getKeyframes() returns expected values for animations with filter properties and missing keyframes", "Chrome fails it too");
    }

    private static List<Keyframe> frames(UIElement div) {
        return ((KeyframeEffect) div.getAnimations().get(0).effect()).keyframes();
    }

    private static CgEasing easing(String css) {
        return Keyframe.of().easing(css).easing();
    }

    private static void assertFrames(List<Keyframe> frames, String... expected) {
        assertEquals(expected.length, frames.size());
        for (int i = 0; i < expected.length; i++) assertFrame(frames.get(i), expected[i]);
    }

    /** {@code "0.5 ease auto color: red; left: 10px"}: the offset, easing, composite and the values, all of them. */
    private static void assertFrame(Keyframe frame, String expected) {
        String[] head = expected.split(" (?=(?:auto|replace|add|accumulate)\\b)", 2);
        String[] offset = head[0].split(" ", 2), rest = head[1].split(" ", 2);
        assertEquals(Double.parseDouble(offset[0]), frame.computedOffset(), 1e-6);
        assertEquals(easing(offset[1]), frame.easing());
        assertEquals(rest[0], frame.composite() == null ? "auto" : frame.composite().name().toLowerCase(Locale.ROOT));
        Map<String, Object> want = new TreeMap<>(), has = new TreeMap<>();
        if (rest.length > 1) {
            for (String each : rest[1].split("; ")) {
                String[] pair = each.split(": ", 2);
                want.put(pair[0], value(pair[0], pair[1]));
            }
        }
        frame.text().forEach((name, text) -> has.put(name, value(name, text)));
        frame.typed().forEach((property, typed) -> has.put(property.name, typed));
        assertEquals(want, has);
    }

    private static Object value(String property, String text) {
        return DeclarationParser.parseBlock(property + ": " + text).get(0).value().compute();
    }
}
