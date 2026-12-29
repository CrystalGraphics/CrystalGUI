package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/display-none-dont-cancel.tentative.html}. */
final class CssDisplayNoneKeeps extends CssPage {

    CssDisplayNoneKeeps() {
        super("css/css-animations/display-none-dont-cancel.tentative.html",
                "@keyframes display1 { 0% { display: none } 100% { display: inline } } @keyframes display2 { 0% { display: var(--none-value) } 100% { display: inline } } @keyframes display3 { 0% { display: none } 100% { display: none } } @keyframes display4 { 0% { display: var(--none-value) } 100% { display: var(--none-value) } } @keyframes display5 { 0% { --display: none } 100% { --display: none } } .animate1 { animation: display1 1s infinite } .animate2 { animation: display2 1s infinite } .animate3 { animation: display3 1s infinite } .animate4 { animation: display4 1s infinite } .animate5 { animation: display5 1s infinite } #target2 { --none-value: none } #target4 { --none-value: none } #target5 { display: var(--display, block) }");
        css("display:none animating to display:inline should be inline for the whole animation.", () -> {
            UIElement target = addDiv();
            target.setId("target1");
            frame(16);
            target.addClass("animate1");
            frame(16);
            frame(16);
            assertStyle(target, "display", "inline");
            assertEquals(1, heard(target).stream().filter(each -> each.phase() == AnimationPhase.START).count());
        });
        css("A CSS variable of display:none animating to display:inline should be inline for the whole animation.", () -> {
            UIElement target = addDiv();
            target.setId("target2");
            frame(16);
            target.addClass("animate2");
            frame(16);
            frame(16);
            assertStyle(target, "display", "inline");
            assertEquals(1, heard(target).stream().filter(each -> each.phase() == AnimationPhase.START).count());
        });
        css("Animating from display:none to display:none should not cancel the animation.", () -> {
            UIElement target = addDiv();
            target.setId("target3");
            frame(16);
            target.addClass("animate3");
            frame(16);
            frame(16);
            assertStyle(target, "display", "none");
            assertEquals(1, heard(target).stream().filter(each -> each.phase() == AnimationPhase.START).count());
        });
        css("Animating from display:none to display:none with an intermediate variable should not cancel the animation.", () -> {
            UIElement target = addDiv();
            target.setId("target4");
            frame(16);
            target.addClass("animate4");
            frame(16);
            frame(16);
            assertStyle(target, "display", "none");
            assertEquals(1, heard(target).stream().filter(each -> each.phase() == AnimationPhase.START).count());
        });
        css("Animating a variable of \"none\" which gets set to display elsewhere should not cancel the animation.", () -> {
            UIElement target = addDiv();
            target.setId("target5");
            frame(16);
            target.addClass("animate5");
            frame(16);
            frame(16);
            assertStyle(target, "display", "none");
            assertEquals(1, heard(target).stream().filter(each -> each.phase() == AnimationPhase.START).count());
        });
    }
}
