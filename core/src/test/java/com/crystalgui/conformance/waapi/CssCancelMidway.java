package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transitioncancel-003.html}. */
final class CssCancelMidway extends CssPage {

    CssCancelMidway() {
        super("css/css-transitions/transitioncancel-003.html",
                "");
        css("Mid-transition transition changes affect subsequent transitions", () -> {
            UIElement div = addDiv("transition", "width 5000ms", "width", "0px");
            List<String> said = transitions(div);
            styleOf(div, "width");
            style(div, "width", "100px");
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("RUN")));
            style(div, "transition", "width 0s 5000ms");
            assertNotEquals("100.0px", styleOf(div, "width"));
            style(div, "width", "200px");
            assertNotEquals("200.0px", styleOf(div, "width"));
            frame(16);
            frame(5100);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("END")));
            assertStyle(div, "width", "200px");
        });
    }
}
