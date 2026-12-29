package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-background-position-with-edge-offset.html}. */
final class CssEdgeOffset extends CssPage {

    CssEdgeOffset() {
        super("css/css-transitions/transition-background-position-with-edge-offset.html",
                "#test { height: 200px; background-repeat: no-repeat; transition-duration: 100s; transition-property: background-position; transition-timing-function: step-end }");
        css("background-position not equals to end value", () -> {
            UIElement div = addDiv();
            div.setId("test");
            style(div, "background-position", "left 10px top 10px");
            styleOf(div, "background-position-x");
            style(div, "background-position", "right 10px bottom 10px");
            String shown = styleOf(div, "background-position-x");
            UIElement end = addDiv("background-position", "right 10px bottom 10px");
            assertNotEquals(styleOf(end, "background-position-x"), shown);
        });
    }
}
