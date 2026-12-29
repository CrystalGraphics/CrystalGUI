package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/starting-style-name-defining-rules.html}. */
final class CssStartingNames extends CssPage {

    CssStartingNames() {
        super("css/css-transitions/starting-style-name-defining-rules.html",
                "@starting-style { @keyframes anim { from { color: green } to { color: red } } @layer first; } @layer second { #target.not_start { background-color: green } } @layer first { #target.not_start { background-color: red } } #target.not_start { animation-name: anim; animation-duration: 60s; animation-timing-function: step-end; font-size: 20px } #target { display: inline-block }");
        css("@keyframes and @layer in @starting-style apply", () -> {
            UIElement target = addDiv();
            target.setId("target");
            frame(16);
            target.addClass("not_start");
            assertStyle(target, "color", "rgb(0, 128, 0)");
            assertStyle(target, "background-color", "rgb(0, 128, 0)");
        });
        leaveOut("Load @font-face from @starting-style rule", "Chrome's Ahem font is not one of ours");
    }
}
