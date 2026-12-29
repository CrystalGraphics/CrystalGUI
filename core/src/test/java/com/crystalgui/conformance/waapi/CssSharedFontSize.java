package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-base-response-003.html}. */
final class CssSharedFontSize extends CssPage {

    CssSharedFontSize() {
        super("css/css-transitions/transition-base-response-003.html",
                ".box { font-size: 10px; min-width: 1em; transition: font-size steps(2, start) 10s } .change { font-size: 20px }");
        css("Identical elements are all responsive to font-size transition", () -> {
            List<UIElement> divs = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                UIElement made = addDiv();
                made.addClass("box");
                divs.add(made);
            }
            for (UIElement div : divs) {
                styleOf(div, "min-width");
                div.addClass("change");
                assertEquals("15px", styleOf(div, "min-width").replace(".0px", "px"));
            }
        });
    }
}
