package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertFalse;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/events-007.html}. */
final class CssEventsDisplayNone extends CssPage {

    CssEventsDisplayNone() {
        super("css/css-transitions/events-007.html",
                "");
        css("transitionend should not be fired if the element is made display:none during the transition", () -> {
            UIElement div = addDiv("transition", "background-color 0.4s", "background-color", "red");
            List<String> said = transitions(div);
            styleOf(div, "background-color");
            style(div, "background-color", "blue");
            frame(16);
            style(div, "display", "none");
            frame(16);
            frame(500);
            frame(16);
            assertFalse(said.toString(), said.stream().anyMatch(each -> each.startsWith("END")));
        });
    }
}
