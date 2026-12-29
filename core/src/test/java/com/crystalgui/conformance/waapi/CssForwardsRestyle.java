package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-fill-mode-forwards-restyle.html}. */
final class CssForwardsRestyle extends CssPage {

    CssForwardsRestyle() {
        super("css/css-animations/animation-fill-mode-forwards-restyle.html",
                "@keyframes grow { from { width: 0px } to { width: 500px } } .restyled { background-color: blue }");
        css("animation-fill-mode: forwards keeps applying end values across restyles after animationend", () -> {
            UIElement div = addDiv("width", "50px", "height", "50px", "animation", "grow 0.1s linear forwards");
            assertStyle(div, "width", "0px");
            frame(16);
            frame(200);
            frame(16);
            assertStyle(div, "width", "500px");
            div.addClass("restyled");
            assertStyle(div, "width", "500px");
        });
    }
}
