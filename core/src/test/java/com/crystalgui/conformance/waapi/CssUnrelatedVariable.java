package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/keyframes-unrelated-custom-property.html}. */
final class CssUnrelatedVariable extends CssPage {

    CssUnrelatedVariable() {
        super("css/css-animations/keyframes-unrelated-custom-property.html",
                "@keyframes test { 0% { --x: green } 100% { --x: green } 0% { --unused: yellow } } #div { animation: test 10s linear paused; background-color: var(--x, red) }");
        css("Unrelated custom properties do not conflict with each other", () -> {
            UIElement div = addDiv();
            div.setId("div");
            assertStyle(div, "background-color", "green");
        });
    }
}
