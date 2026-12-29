package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-important-with-transition.html}. */
final class CssImportantTransition extends CssPage {

    CssImportantTransition() {
        super("css/css-animations/animation-important-with-transition.html",
                "@keyframes changeColor { from { color: rgb(0, 0, 255) } to { color: rgb(0, 0, 255) } } @keyframes changeColorAndOpacity { from { color: rgb(0, 0, 255); opacity: 0 } to { color: rgb(0, 0, 255); opacity: 0 } } #target1 { color: rgb(255, 0, 0) !important; opacity: 1; transition: opacity 1000s steps(1); animation: changeColor 1000s forwards } #target2 { transition: color 1000s linear } #target2.green { color: rgb(0, 128, 0) !important } #target2.red { color: rgb(255, 0, 0) !important } #target3 { color: rgb(255, 0, 0) !important; transition: opacity 1000s linear; animation: changeColor 1000s forwards } #target3.start { opacity: 1 !important } #target3.end { opacity: 0.5 !important } #target4 { color: rgb(255, 0, 0) !important; opacity: 1 !important; background-color: white; transition: background-color 1000s steps(1); animation: changeColorAndOpacity 1000s forwards }");
        css("!important overrides animation when no transition is running", () -> {
            UIElement target = addDiv();
            target.setId("target1");
            assertStyle(target, "color", "rgb(255, 0, 0)");
        });
        css("!important overrides animation even when a CSS transition is concurrently running", () -> {
            UIElement target = addDiv();
            target.setId("target1");
            styleOf(target, "color");
            style(target, "opacity", "0.5");
            List<Animation> all = target.getAnimations();
            assertEquals(2, all.size());
            assertNotNull(all.get(0).transitionProperty());
            assertNotNull(all.get(1).animationName());
            assertStyle(target, "color", "rgb(255, 0, 0)");
        });
        css("!important does not override a running CSS transition", () -> {
            UIElement target = addDiv();
            target.setId("target2");
            target.addClass("green");
            assertStyle(target, "color", "rgb(0, 128, 0)");
            target.removeClass("green");
            target.addClass("red");
            List<Animation> all = target.getAnimations();
            assertEquals(1, all.size());
            assertNotNull(all.get(0).transitionProperty());
            assertNotEquals("-65536", styleOf(target, "color"));
        });
        css("!important overrides animation but not transition on the same element", () -> {
            UIElement target = addDiv();
            target.setId("target3");
            target.addClass("start");
            styleOf(target, "color");
            target.removeClass("start");
            target.addClass("end");
            List<Animation> all = target.getAnimations();
            assertEquals(2, all.size());
            assertTrue(all.stream().anyMatch(each -> each.transitionProperty() != null));
            assertTrue(all.stream().anyMatch(each -> each.animationName() != null));
            assertStyle(target, "color", "rgb(255, 0, 0)");
            assertNotEquals("0.5", styleOf(target, "opacity"));
        });
        css("!important overrides multiple animated properties even with a concurrent transition", () -> {
            UIElement target = addDiv();
            target.setId("target4");
            styleOf(target, "color");
            style(target, "background-color", "rgb(0, 128, 0)");
            List<Animation> all = target.getAnimations();
            assertTrue(all.stream().anyMatch(each -> each.transitionProperty() != null));
            assertTrue(all.stream().anyMatch(each -> each.animationName() != null));
            assertStyle(target, "color", "rgb(255, 0, 0)");
            assertStyle(target, "opacity", "1");
        });
    }
}
