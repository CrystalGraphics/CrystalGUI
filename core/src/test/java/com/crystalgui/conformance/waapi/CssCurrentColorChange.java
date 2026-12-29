package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/currentcolor-animation-001.html}. */
final class CssCurrentColorChange extends CssPage {

    CssCurrentColorChange() {
        super("css/css-transitions/currentcolor-animation-001.html",
                "#test { background-color: currentcolor }");
        css("Transition does not occur when the value is currentcolor and color changes", () -> {
            UIElement div = addDiv();
            div.setId("test");
            style(div, "color", "red");
            styleOf(div, "background-color");
            style(div, "transition", "background-color linear 50s -10s");
            style(div, "color", "blue");
            String after = styleOf(div, "background-color");
            style(div, "transition", "");
            style(div, "background-color", "rgb(204, 0, 51)");
            String quarter = styleOf(div, "background-color");
            style(div, "background-color", "blue");
            String last = styleOf(div, "background-color");
            assertNotEquals(quarter, after);
            assertEquals(last, after);
        });
    }
}
