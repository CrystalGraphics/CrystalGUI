package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-zero-duration-with-delay.html}. */
final class CssZeroWithDelay extends CssPage {

    CssZeroWithDelay() {
        super("css/css-transitions/transition-zero-duration-with-delay.html",
                "");
        css("0-duration transition with delay applies change after delay period", () -> {
            UIElement div = addDiv("transition", "width 0.1s", "width", "0px");
            List<String> said = transitions(div);
            styleOf(div, "width");
            style(div, "width", "100px");
            frame(16);
            frame(150);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("END")));
            said.clear();
            style(div, "transition", "width 0s linear 0.3s");
            style(div, "width", "0px");
            assertStyle(div, "width", "100px");
            frame(16);
            frame(350);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("END")));
            assertStyle(div, "width", "0px");
        });
    }
}
