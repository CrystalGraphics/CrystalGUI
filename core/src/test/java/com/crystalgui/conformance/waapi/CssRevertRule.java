package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/revert-rule-keyframes.html}. */
final class CssRevertRule extends CssPage {

    CssRevertRule() {
        super("css/css-animations/revert-rule-keyframes.html",
                "@property --x { syntax: '<length>'; inherits: false; initial-value: 0px } @keyframes anim { from { width: revert-rule; --x: revert-rule } to { width: 200px; --x: 200px } } #target { width: 100px; --x: 100px; animation: anim 3600s steps(2, start) }");
        css("revert-rule in keyframes (width)", () -> {
            UIElement target = addDiv();
            target.setId("target");
            assertStyle(target, "width", "150px");
        });
        css("revert-rule in keyframes (--x)", () -> {
            UIElement target = addDiv();
            target.setId("target");
            frame(0);
            assertEquals("150px", target.getStyle().environment().get("--x"));
        });
    }
}
