package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/revert-rule-keyframes-dynamic.html}. */
final class CssRevertRuleDynamic extends CssPage {

    CssRevertRuleDynamic() {
        super("css/css-animations/revert-rule-keyframes-dynamic.html",
                "@property --x { syntax: '<length>'; inherits: false; initial-value: 0px } @keyframes anim { from { width: revert-rule } to { width: 200px } } @keyframes anim-custom { from { --x: revert-rule } to { --x: 200px } } #target { width: 100px; --x: 100px; animation: anim 3600s steps(2, start), anim-custom 3600s steps(2, start) }");
        css("revert-rule in keyframes, reverted-to value changing (standard property)", () -> {
            UIElement target = addDiv();
            target.setId("target");
            assertStyle(target, "width", "150px");
            style(target, "width", "120px");
            assertStyle(target, "width", "160px");
        });
        css("revert-rule in keyframes, reverted-to value changing (custom property)", () -> {
            UIElement target = addDiv();
            target.setId("target");
            frame(0);
            assertEquals("150px", target.getStyle().environment().get("--x"));
            style(target, "--x", "120px");
            frame(0);
            assertEquals("160px", target.getStyle().environment().get("--x"));
        });
    }
}
