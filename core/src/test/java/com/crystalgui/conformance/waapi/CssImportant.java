package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgraphics.easing.CgStepsEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-important-001.html}. */
final class CssImportant extends CssPage {

    CssImportant() {
        super("css/css-animations/animation-important-001.html",
                "@property --length-1 { syntax: '<length>'; initial-value: 0px; inherits: false } @property --length-2 { syntax: '<length>'; initial-value: 0px; inherits: false } @keyframes bgcolor_animation { from { background-color: rgb(10, 10, 10) } to { background-color: rgb(20, 20, 20) } } @keyframes color_and_bg_animation { from { background-color: rgb(10, 10, 10); color: rgb(10, 10, 10) } to { background-color: rgb(20, 20, 20); color: rgb(20, 20, 20) } } element, ::before { animation-duration: 1000s; animation-delay: -500s; animation-timing-function: steps(2, end) } #target1 { animation-name: bgcolor_animation } #target2 { background-color: rgb(0, 128, 0) !important; animation-name: bgcolor_animation } #target3 { color: rgb(0, 128, 0) !important; animation-name: color_and_bg_animation } #target4::before { color: rgb(0, 128, 0) !important; animation-name: color_and_bg_animation; content: ' ' } #target5 { animation-name: color_and_bg_animation } #target6 { background-color: white; color: white !important } #target7 { --length-1: 10px; --length-2: 10px !important }");
        css("Interpolated value is observable", () -> {
            UIElement target = addDiv();
            target.setId("target1");
            assertStyle(target, "background-color", "rgb(15, 15, 15)");
        });
        css("Important rules override animations", () -> {
            UIElement target = addDiv();
            target.setId("target2");
            assertStyle(target, "background-color", "rgb(0, 128, 0)");
        });
        css("Non-overriden interpolations are observable", () -> {
            UIElement target = addDiv();
            target.setId("target3");
            assertStyle(target, "color", "rgb(0, 128, 0)");
            assertStyle(target, "background-color", "rgb(15, 15, 15)");
        });
        css("Important rules override animations (::before)", () -> {
            UIElement target = addDiv();
            target.setId("target4");
            UIElement before = before(target);
            assertStyle(before, "color", "rgb(0, 128, 0)");
            assertStyle(before, "background-color", "rgb(15, 15, 15)");
        });
        css("Important rules do not override animations on :visited as seen from JS", () -> {
            UIElement target = addDiv();
            target.setId("target5");
            assertStyle(target, "color", "rgb(15, 15, 15)");
            assertStyle(target, "background-color", "rgb(15, 15, 15)");
        });
        css("Standard property animations appearing via setKeyframes do not override important declarations", () -> {
            UIElement target = addDiv();
            target.setId("target6");
            styleOf(target, "background-color");
            Animation animation = target.animate(List.of(
                    Keyframe.at(0).set("background-color", "rgb(10, 10, 10)"),
                    Keyframe.at(1).set("background-color", "rgb(20, 20, 20)")),
                    EffectTiming.of(1000000).delay(-500000).easing(CgEasings.steps(2, CgStepsEasing.Jump.END)));
            assertStyle(target, "background-color", "rgb(15, 15, 15)");
            assertStyle(target, "color", "rgb(255, 255, 255)");
            ((KeyframeEffect) animation.effect()).keyframes(List.of(
                    Keyframe.at(0).set("color", "rgb(10, 10, 10)"),
                    Keyframe.at(1).set("color", "rgb(20, 20, 20)")));
            assertStyle(target, "background-color", "rgb(255, 255, 255)");
            assertStyle(target, "color", "rgb(255, 255, 255)");
        });
        css("Custom property animations appearing via setKeyframes do not override important declarations", () -> {
            UIElement target = addDiv();
            target.setId("target7");
            styleOf(target, "color");
            Animation animation = target.animate(List.of(
                    Keyframe.at(0).set("--length-1", "100px"),
                    Keyframe.at(1).set("--length-1", "200px")),
                    EffectTiming.of(1000000).delay(-500000).easing(CgEasings.steps(2, CgStepsEasing.Jump.END)));
            assertEquals("150px", variable(target, "--length-1"));
            assertEquals("10px", variable(target, "--length-2"));
            ((KeyframeEffect) animation.effect()).keyframes(List.of(
                    Keyframe.at(0).set("--length-2", "100px"),
                    Keyframe.at(1).set("--length-2", "200px")));
            assertEquals("10px", variable(target, "--length-1"));
            assertEquals("10px", variable(target, "--length-2"));
        });
    }

    private String variable(UIElement element, String name) {
        frame(0);
        return element.getStyle().environment().get(name);
    }

    private UIElement before(UIElement target) {
        frame(0);
        for (UIElement child : target.composedChildren()) {
            if (child.generatedFor() == target && child.generatedName().equals("::before")) return child;
        }
        throw new AssertionError("no ::before");
    }
}
