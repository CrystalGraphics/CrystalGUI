package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/non-rendered-element-004.tentative.html}. */
final class CssNotRenderedMarker extends CssPage {

    CssNotRenderedMarker() {
        super("css/css-transitions/non-rendered-element-004.tentative.html",
                ".init::marker { color: red; transition: color 100s } .init.change::marker { color: green }");
        css("Transitions on ::marker pseudo-elements are canceled when the parent display type is no longer list-item", () -> {
            UIElement div = addDiv("display", "list-item");
            div.addClass("init");
            List<String> said = transitions(div);
            styleOf(div, "color");
            frame(16);
            div.addClass("change");
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("RUN color")));
            style(div, "display", "block");
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("CANCEL color")));
        });
    }
}
