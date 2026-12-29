package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-base-response-003.html}. */
final class CssBaseResponseSiblings extends CssPage {

    CssBaseResponseSiblings() {
        super("css/css-animations/animation-base-response-003.html",
                "@keyframes font_size_animation { from { font-size: 10px } to { font-size: 20px } } .same { font-size: 1px; min-width: 1em; animation: font_size_animation steps(2, end) 1000s -500s }");
        css("Identical elements are all responsive to font-size animation", () -> {
            for (int i = 0; i < 3; i++) {
                UIElement div = addDiv();
                div.addClass("same");
                assertStyle(div, "min-width", "15px");
            }
        });
    }
}
