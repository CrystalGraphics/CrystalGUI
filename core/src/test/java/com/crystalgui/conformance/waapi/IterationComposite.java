package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.util.regex.Pattern;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

import org.joml.Matrix4f;

final class IterationComposite extends WaapiPage {

    IterationComposite() {
        super("web-animations/animation-model/keyframe-effects/effect-value-iteration-composite-operation.html");
        test("iteration composition of discrete type animation (align-content)", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "align-content", "flex-start", "flex-end");
            anim.currentTime(D / 2);
            frame(0);
            assertStyle(div, "align-content", "flex-end");
            anim.currentTime(D * 2);
            frame(0);
            assertStyle(div, "align-content", "flex-start");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "align-content", "flex-end");
        });
        test("iteration composition of <length> type animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "margin-left", "0px", "10px");
            anim.currentTime(D / 2);
            frame(0);
            assertStyle(div, "margin-left", "5px");
            anim.currentTime(D * 2);
            frame(0);
            assertStyle(div, "margin-left", "20px");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "margin-left", "25px");
        });
        test("iteration composition of <percentage> type animation", () -> {
            UIElement parent = createDiv();
            inline(parent, "width", "100px");
            UIElement div = createDiv();
            parent.append(div);
            Animation anim = accumulating(div, "width", "0%", "50%");
            anim.currentTime(D / 2);
            frame(0);
            assertEquals(25, div.box().width(), 0.01);
            anim.currentTime(D * 2);
            frame(0);
            assertEquals(100, div.box().width(), 0.01);
            anim.currentTime(D * 2.5);
            frame(0);
            assertEquals(125, div.box().width(), 0.01);
        });
        test("iteration composition of <color> type animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "color", "rgb(0, 0, 0)", "rgb(120, 120, 120)");
            anim.currentTime(D / 2);
            frame(0);
            assertStyle(div, "color", "rgb(60, 60, 60)");
            anim.currentTime(D * 2);
            frame(0);
            assertStyle(div, "color", "rgb(240, 240, 240)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "color", "rgb(255, 255, 255)");
        });
        test("iteration composition of <color> type animation that green component is decreasing", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "color", "rgb(0, 120, 0)", "rgb(60, 60, 60)");
            anim.currentTime(D / 2);
            frame(0);
            assertStyle(div, "color", "rgb(30, 90, 30)");
            anim.currentTime(D * 2);
            frame(0);
            assertStyle(div, "color", "rgb(120, 240, 120)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "color", "rgb(150, 210, 150)");
        });
        test("iteration composition of <number> type animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "flex-grow", "0", "10");
            anim.currentTime(D / 2);
            frame(0);
            assertStyle(div, "flex-grow", "5");
            anim.currentTime(D * 2);
            frame(0);
            assertStyle(div, "flex-grow", "20");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "flex-grow", "25");
        });
        test("iteration composition of <shape> type animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "clip", "rect(0px, 0px, 0px, 0px)", "rect(10px, 10px, 10px, 10px)");
            anim.currentTime(D / 2);
            frame(0);
            assertStyle(div, "clip", "inset(5px calc(100% - 5px) calc(100% - 5px) 5px)");
            anim.currentTime(D * 2);
            frame(0);
            assertStyle(div, "clip", "inset(20px calc(100% - 20px) calc(100% - 20px) 20px)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "clip", "inset(25px calc(100% - 25px) calc(100% - 25px) 25px)");
        });
        test("iteration composition of <calc()> value animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "width", "calc(0vw + 0px)", "calc(0vw + 10px)");
            anim.currentTime(D / 2);
            frame(0);
            assertEquals(5, div.box().width(), 0.01);
            anim.currentTime(D * 2);
            frame(0);
            assertEquals(20, div.box().width(), 0.01);
            anim.currentTime(D * 2.5);
            frame(0);
            assertEquals(25, div.box().width(), 0.01);
        });
        test("iteration composition of <calc()> value animation that the values can'tbe reduced", () -> {
            UIElement parent = createDiv();
            inline(parent, "width", "100px");
            UIElement div = createDiv();
            parent.append(div);
            Animation anim = accumulating(div, "width", "calc(0% + 0px)", "calc(10% + 10px)");
            anim.currentTime(D / 2);
            frame(0);
            assertEquals(10, div.box().width(), 0.01);
            anim.currentTime(D * 2);
            frame(0);
            assertEquals(40, div.box().width(), 0.01);
            anim.currentTime(D * 2.5);
            frame(0);
            assertEquals(50, div.box().width(), 0.01);
        });
        test("iteration composition of opacity animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "opacity", "0", "0.4");
            anim.currentTime(D / 2);
            frame(0);
            assertEquals(0.2, div.computedStyle().get(StylePropertyRegistry.OPACITY), 1e-4);
            anim.currentTime(D * 2);
            frame(0);
            assertEquals(0.8, div.computedStyle().get(StylePropertyRegistry.OPACITY), 1e-4);
            anim.currentTime(D * 2.5);
            frame(0);
            assertEquals(1, div.computedStyle().get(StylePropertyRegistry.OPACITY), 1e-4);
        });
        test("iteration composition of box-shadow animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "box-shadow", "rgb(0, 0, 0) 0px 0px 0px 0px", "rgb(120, 120, 120) 10px 10px 10px 0px");
            anim.currentTime(D / 2);
            frame(0);
            assertStyle(div, "box-shadow", "rgb(60, 60, 60) 5px 5px 5px 0px");
            anim.currentTime(D * 2);
            frame(0);
            assertStyle(div, "box-shadow", "rgb(240, 240, 240) 20px 20px 20px 0px");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "box-shadow", "rgb(255, 255, 255) 25px 25px 25px 0px");
        });
        test("iteration composition of filter blur animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "filter", "blur(0px)", "blur(10px)");
            anim.currentTime(D / 2);
            frame(0);
            assertRounded(div, "filter", "blur(5px)");
            anim.currentTime(D * 2);
            frame(0);
            assertRounded(div, "filter", "blur(20px)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertRounded(div, "filter", "blur(25px)");
        });
        test("iteration composition of filter brightness for different unit animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "filter", "brightness(1)", "brightness(180%)");
            anim.currentTime(D / 2);
            frame(0);
            assertRounded(div, "filter", "brightness(1.4)");
            anim.currentTime(D * 2);
            frame(0);
            assertRounded(div, "filter", "brightness(2.6)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertRounded(div, "filter", "brightness(3)");
        });
        test("iteration composition of filter brightness animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "filter", "brightness(0)", "brightness(1)");
            anim.currentTime(D / 2);
            frame(0);
            assertRounded(div, "filter", "brightness(0.5)");
            anim.currentTime(D * 2);
            frame(0);
            assertRounded(div, "filter", "brightness(0)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertRounded(div, "filter", "brightness(0.5)");
        });
        test("iteration composition of filter drop-shadow animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "filter", "drop-shadow(rgb(0, 0, 0) 0px 0px 0px)", "drop-shadow(rgb(120, 120, 120) 10px 10px 10px)");
            anim.currentTime(D / 2);
            frame(0);
            assertRounded(div, "filter", "drop-shadow(rgb(60, 60, 60) 5px 5px 5px)");
            anim.currentTime(D * 2);
            frame(0);
            assertRounded(div, "filter", "drop-shadow(rgb(240, 240, 240) 20px 20px 20px)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertRounded(div, "filter", "drop-shadow(rgb(255, 255, 255) 25px 25px 25px)");
        });
        test("iteration composition of same filter list animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "filter", "brightness(1) contrast(1)", "brightness(2) contrast(2)");
            anim.currentTime(D / 2);
            frame(0);
            assertRounded(div, "filter", "brightness(1.5) contrast(1.5)");
            anim.currentTime(D * 2);
            frame(0);
            assertRounded(div, "filter", "brightness(3) contrast(3)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertRounded(div, "filter", "brightness(3.5) contrast(3.5)");
        });
        test("iteration composition of discrete filter list because of mismatch of the order", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "filter", "brightness(1) contrast(1)", "contrast(2) brightness(2)");
            anim.currentTime(D / 2);
            frame(0);
            assertRounded(div, "filter", "contrast(2) brightness(2)");
            anim.currentTime(D * 2);
            frame(0);
            assertRounded(div, "filter", "brightness(1) contrast(1)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertRounded(div, "filter", "contrast(4) brightness(4)");
        });
        test("iteration composition of different length filter list animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "filter", "sepia(0)", "sepia(1) contrast(2)");
            anim.currentTime(D / 2);
            frame(0);
            assertRounded(div, "filter", "sepia(0.5) contrast(1.5)");
            anim.currentTime(D * 2);
            frame(0);
            assertRounded(div, "filter", "sepia(1) contrast(3)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertRounded(div, "filter", "sepia(1) contrast(3.5)");
        });
        test("iteration composition of long-to-short filter list", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "filter", "sepia(1) contrast(2)", "sepia(0)");
            anim.currentTime(D / 2);
            frame(0);
            assertRounded(div, "filter", "sepia(0.5) contrast(1.5)");
            anim.currentTime(D * 2);
            frame(0);
            assertRounded(div, "filter", "sepia(1) contrast(2)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertRounded(div, "filter", "sepia(0.5) contrast(1.5)");
        });
        test("iteration composition of transform(rotate) animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "transform", "rotate(0deg)", "rotate(180deg)");
            anim.currentTime(D / 2);
            frame(0);
            assertTransform(div, "matrix(0, 1, -1, 0, 0, 0)");
            anim.currentTime(D * 2);
            frame(0);
            assertTransform(div, "matrix(1, 0, 0, 1, 0, 0)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertTransform(div, "matrix(0, 1, -1, 0, 0, 0)");
        });
        test("iteration composition of transform: [ scale(0), scale(1) ] animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "transform", "scale(0)", "scale(1)");
            anim.currentTime(D / 2);
            frame(0);
            assertTransform(div, "matrix(0.5, 0, 0, 0.5, 0, 0)");
            anim.currentTime(D * 2);
            frame(0);
            assertTransform(div, "matrix(0, 0, 0, 0, 0, 0)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertTransform(div, "matrix(0.5, 0, 0, 0.5, 0, 0)");
        });
        test("iteration composition of transform: [ scale(1), scale(2) ] animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "transform", "scale(1)", "scale(2)");
            anim.currentTime(D / 2);
            frame(0);
            assertTransform(div, "matrix(1.5, 0, 0, 1.5, 0, 0)");
            anim.currentTime(D * 2);
            frame(0);
            assertTransform(div, "matrix(3, 0, 0, 3, 0, 0)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertTransform(div, "matrix(3.5, 0, 0, 3.5, 0, 0)");
        });
        test("iteration composition of transform: scale(2) animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "transform", "scale(0)", "scale(2)");
            anim.currentTime(D / 2);
            frame(0);
            assertTransform(div, "matrix(1, 0, 0, 1, 0, 0)");
            anim.currentTime(D * 2);
            frame(0);
            assertTransform(div, "matrix(2, 0, 0, 2, 0, 0)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertTransform(div, "matrix(3, 0, 0, 3, 0, 0)");
        });
        test("iteration composition of transform list animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "transform", "rotate(0deg) translateX(0px)", "rotate(180deg) translateX(10px)");
            anim.currentTime(D / 2);
            frame(0);
            assertTransform(div, "matrix(0, 1, -1, 0, 0, 5)");
            anim.currentTime(D * 2);
            frame(0);
            assertTransform(div, "matrix(1, 0, 0, 1, 20, 0)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertTransform(div, "matrix(0, 1, -1, 0, 0, 25)");
        });
        test("iteration composition of transform of matrix function", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "transform", "matrix(2, 0, 0, 2, 0, 0)", "matrix(3, 0, 0, 3, 30, 0)");
            anim.currentTime(D / 2);
            frame(0);
            assertTransform(div, "matrix(2.5, 0, 0, 2.5, 15, 0)");
            anim.currentTime(D * 2);
            frame(0);
            assertTransform(div, "matrix(6, 0, 0, 6, 60, 0)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertTransform(div, "matrix(6.5, 0, 0, 6.5, 75, 0)");
        });
        test("iteration composition of transform list animation whose order is mismatched", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "transform", "translateX(0px) scale(2)", "scale(3) translateX(10px)");
            anim.currentTime(D / 2);
            frame(0);
            assertTransform(div, "matrix(2.5, 0, 0, 2.5, 15, 0)");
            anim.currentTime(D * 2);
            frame(0);
            assertTransform(div, "matrix(6, 0, 0, 6, 60, 0)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertTransform(div, "matrix(6.5, 0, 0, 6.5, 135, 0)");
        });
        test("iteration composition of transform list animation whose order is mismatched because of missing functions", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "transform", "translateX(0px)", "scale(2) translateX(10px)");
            anim.currentTime(D / 2);
            frame(0);
            assertTransform(div, "matrix(1.5, 0, 0, 1.5, 10, 0)");
            anim.currentTime(D * 2);
            frame(0);
            assertTransform(div, "matrix(3, 0, 0, 3, 40, 0)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertTransform(div, "matrix(3.5, 0, 0, 3.5, 80, 0)");
        });
        test("iteration composition of transform from none to translate", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "transform", "none", "translateX(10px)");
            anim.currentTime(D / 2);
            frame(0);
            assertTransform(div, "matrix(1, 0, 0, 1, 5, 0)");
            anim.currentTime(D * 2);
            frame(0);
            assertTransform(div, "matrix(1, 0, 0, 1, 20, 0)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertTransform(div, "matrix(1, 0, 0, 1, 25, 0)");
        });
        test("iteration composition of transform of matrix3d function", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "transform", "matrix3d(1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 30, 1)", "matrix3d(1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 50, 1)");
            anim.currentTime(D / 2);
            frame(0);
            assertTransform(div, "matrix3d(1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 40, 1)");
            anim.currentTime(D * 2);
            frame(0);
            assertTransform(div, "matrix3d(1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 130, 1)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertTransform(div, "matrix3d(1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 140, 1)");
        });
        test("iteration composition of transform of rotate3d function", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "transform", "rotate3d(1, 1, 0, 0deg)", "rotate3d(1, 1, 0, 90deg)");
            anim.currentTime(0);
            frame(0);
            assertTransform(div, "matrix(1, 0, 0, 1, 0, 0)");
            anim.currentTime(D * 2);
            frame(0);
            assertTransform(div, "rotate3d(1, 1, 0, 180deg)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertTransform(div, "rotate3d(1, 1, 0, 225deg)");
        });
        test("iteration composition starts with non-zero value animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "margin-left", "10px", "20px");
            anim.currentTime(D / 2);
            frame(0);
            assertStyle(div, "margin-left", "15px");
            anim.currentTime(D * 2);
            frame(0);
            assertStyle(div, "margin-left", "50px");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "margin-left", "55px");
        });
        test("iteration composition with negative final value animation", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "margin-left", "10px", "-10px");
            anim.currentTime(D / 2);
            frame(0);
            assertStyle(div, "margin-left", "0px");
            anim.currentTime(D * 2);
            frame(0);
            assertStyle(div, "margin-left", "-10px");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "margin-left", "-20px");
        });
        test("duration changes with an iteration composition operation of accumulate", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "margin-left", "0px", "10px");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "margin-left", "25px");
            anim.effect().updateTiming(anim.effect().timing().duration(D * 2));
            frame(0);
            assertStyle(div, "margin-left", "12.5px");
            anim.effect().updateTiming(anim.effect().timing().duration(D / 2));
            frame(0);
            assertStyle(div, "margin-left", "50px");
        });
        test("iteration composition of incompatible intrinsic size keywords (accumulation is skipped)", () -> {
            UIElement div = createDiv();
            div.append(new UIText("hello world"));
            frame(0);
            Animation anim = accumulating(div, "width", "min-content", "max-content");
            anim.currentTime(0);
            frame(0);
            float at0 = div.box().width();
            anim.currentTime(D / 2);
            frame(0);
            float at50 = div.box().width();
            assertNotEquals(at0, at50, 0.01f);
            anim.currentTime(D * 2);
            frame(0);
            assertEquals(at0, div.box().width(), 0.01f);
            anim.currentTime(D * 2.5);
            frame(0);
            assertEquals(at50, div.box().width(), 0.01f);
        });
        test("iteration composition of incompatible calc-size() bases (accumulation skipped at 0%, allowed at 50%)", () -> {
            UIElement div = createDiv();
            div.append(new UIText("hello world"));
            frame(0);
            Animation anim = accumulating(div, "width", "calc-size(auto, size)", "calc-size(fit-content, size)");
            anim.currentTime(0);
            frame(0);
            float at0 = div.box().width();
            anim.currentTime(D / 2);
            frame(0);
            float at50 = div.box().width();
            assertNotEquals(at0, at50, 0.01f);
            anim.currentTime(D * 2);
            frame(0);
            assertEquals(at0, div.box().width(), 0.01f);
            anim.currentTime(D * 2.5);
            frame(0);
            assertEquals(at50 * 3, div.box().width(), 0.01f);
        });
        test("iteration composition of animation non-additive units", () -> {
            UIElement div = createDiv();
            inline(div, "font-size", "16px");

            Animation anim = accumulating(div, "line-height", "1", "150%");
            anim.currentTime(D / 2);
            frame(0);
            assertStyle(div, "line-height", "24px");
            anim.currentTime(D * 2);
            frame(0);
            assertStyle(div, "line-height", "1");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "line-height", "72px");
        });
        test("iteration composition of incompatible clip rects (accumulation skipped at 0%, allowed at 50%)", () -> {
            UIElement div = createDiv();
            Animation anim = accumulating(div, "clip", "rect(10px, 50px, 50px, 10px)", "rect(auto, 50px, 50px, 10px)");
            anim.currentTime(D / 2);
            frame(0);
            assertStyle(div, "clip", "rect(auto, 50px, 50px, 10px)");
            anim.currentTime(D * 2);
            frame(0);
            assertStyle(div, "clip", "rect(10px, 50px, 50px, 10px)");
            anim.currentTime(D * 2.5);
            frame(0);
            assertStyle(div, "clip", "rect(auto, 150px, 150px, 30px)");
        });
        leaveOut("iteration composition of complex math functions preserves AST left-to-right operand order", "math is kept worked out, not as written");
    }

    /** As {@link #assertStyle}, with numbers compared to five places. */
    private void assertRounded(UIElement element, String property, String css) {
        UIElement reference = createDiv();
        inline(reference, property, css);
        frame(0);
        assertEquals(rounded(reference, property), rounded(element, property));
    }

    private String rounded(UIElement element, String property) {
        String text = String.valueOf((Object) element.computedStyle().get(StylePropertyRegistry.byName(property)));
        return Pattern.compile("\\d+(\\.\\d+)?").matcher(text)
                .replaceAll(found -> String.valueOf(Math.round(Double.parseDouble(found.group()) * 1e5)));
    }
    private static final double D = 100 * SEC;

    /** {@code element.animate({ property: [from, to] }, ...)}, ten iterations accumulating, paused. */
    private Animation accumulating(UIElement element, String property, String from, String to) {
        Animation animation = element.animate(Keyframe.indexed().values(property, from, to).build(),
                EffectTiming.of(D).iterations(10));
        ((KeyframeEffect) animation.effect()).iterationComposite(Composite.ACCUMULATE);
        animation.pause();
        return animation;
    }

    private float[] cells(UIElement element) {
        Transform transform = element.computedStyle().get(StylePropertyRegistry.TRANSFORM);
        return transform.applyTo(new Matrix4f(), 0f, 0f, element.box().width(), element.box().height(), 0f, 0f)
                .get(new float[16]);
    }

    private void assertTransform(UIElement element, String css) {
        UIElement reference = createDiv();
        inline(reference, "transform", css);
        frame(0);
        assertArrayEquals(css, cells(reference), cells(element), 0.01f);
    }
}
