package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transitioncancel-002.html}. */
final class CssCancelProperty extends CssPage {

    CssCancelProperty() {
        super("css/css-transitions/transitioncancel-002.html",
                "");
        css("Removing a transitioning property from transition-property should trigger transitioncancel", () -> {
            UIElement div = addDiv("transition", "background-color 0.25s", "background-color", "red");
            List<String> said = transitions(div);
            styleOf(div, "background-color");
            style(div, "background-color", "green");
            frame(16);
            style(div, "transition-property", "none");
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.stream().anyMatch(each -> each.startsWith("CANCEL")));
            assertFalse(said.toString(), said.stream().anyMatch(each -> each.startsWith("END")));
        });
    }
}
