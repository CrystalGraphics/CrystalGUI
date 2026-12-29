package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-multiple-from-to-keyframes-with-only-timing-function.html}. */
final class CssMultipleFromTo extends CssPage {

    CssMultipleFromTo() {
        super("css/css-animations/animation-multiple-from-to-keyframes-with-only-timing-function.html",
                "@keyframes multiple-from-to-keyframes { from, to { animation-timing-function: cubic-bezier(0, 0, 1, 1) } from { left: 50px } to { left: 150px } }");
        css("Animations should not use an implicit value when the first rule within a @keyframes rule specifies \"from\" and \"to\" but only specifies a timing function.", () -> {
            UIElement div = addDiv("animation", "multiple-from-to-keyframes 100s -50s linear");
            assertStyle(div, "left", "100px");
        });
    }
}
