package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-duration-infinite-cancelation.html}. */
final class CssInfiniteCancel extends CssPage {

    CssInfiniteCancel() {
        super("css/css-transitions/transition-duration-infinite-cancelation.html",
                "#target { width: 100px; height: 100px; background-color: black; transition: background-color calc(infinity * 1s) ease } #target.transition { background-color: blue; transition-duration: .2s }");
        css("Canceling a transition with transition-duration set to infinite value", () -> {
            UIElement div = addDiv();
            div.setId("target");
            frame(16);
            div.addClass("transition");
            frame(16);
            div.removeClass("transition");
            frame(16);
        });
    }
}
