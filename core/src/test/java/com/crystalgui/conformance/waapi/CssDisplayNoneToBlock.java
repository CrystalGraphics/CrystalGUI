package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/display-none-to-display-block-dont-cancel.tentative.html}. */
final class CssDisplayNoneToBlock extends CssPage {

    CssDisplayNoneToBlock() {
        super("css/css-animations/display-none-to-display-block-dont-cancel.tentative.html",
                "@keyframes display-animation { 0% { display: none } 100% { display: block } } #target { display: none } #target.animate { animation: display-animation 1s; display: block }");
        css("display:none animating to display:block should be block for the whole animation.", () -> {
            UIElement target = addDiv();
            target.setId("target");
            assertStyle(target, "display", "none");
            frame(16);
            target.addClass("animate");
            frame(16);
            frame(16);
            assertStyle(target, "display", "block");
            assertEquals(1, heard(target).stream().filter(each -> each.phase() == AnimationPhase.START).count());
        });
    }
}
